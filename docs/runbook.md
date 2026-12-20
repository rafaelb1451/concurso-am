# Runbook operacional — QB Concurso

Procedimentos de emergência e auditoria para o controle de acesso por plano/certame
(`docs/access-control.md`) e para a LGPD (`docs/lgpd.md`).

---

## 1. Destravar um usuário com bloqueio indevido de certame

Sintoma: o aluno paga (ou foi concedido manualmente), mas recebe **403** ao consultar um certame
que deveria ver. O backend audita a negativa em `acessos_auditoria` com o motivo
`certame fora do plano`.

### 1.1 Diagnosticar

```sql
-- Quem é o usuário?
SELECT id, email, nome FROM usuarios WHERE email = 'aluno@exemplo.com';

-- Qual assinatura está ativa e quais certames estão vinculados a ela?
SELECT a.id, a.usuario_id, p.codigo, a.status, a.periodo_fim, a.libera_pro
FROM assinaturas a
JOIN planos p ON p.id = a.plano_id
WHERE a.usuario_id = <ID_DO_USUARIO>
ORDER BY a.criada_em DESC;

SELECT assinatura_id, concurso
FROM assinatura_certames
WHERE assinatura_id = <ID_DA_ASSINATURA>
ORDER BY concurso;

-- O que o backend registrou de negativa?
SELECT criada_em, recurso, concurso, permitido, motivo, ip
FROM acessos_auditoria
WHERE usuario_id = <ID_DO_USUARIO>
ORDER BY criada_em DESC;
```

> Importante: assinaturas pagas **sem** linhas em `assinatura_certames` caem no *fallback legado* e
> enxergam **todos** os certames (grandfathering). Se o aluno vê tudo, é esse o caso — não é um bug;
> é a migração da V4 preservando o acesso antigo até o admin ajustar.

### 1.2 Corrigir pelo painel (caminho recomendado)

O admin pode conceder/revogar assinaturas pelo painel (roteiro `Admin`):

- `POST /api/admin/assinaturas/conceder` — corpo `{ "email": "aluno@exemplo.com", "plano": "BASICO", "dias": 30 }`.
- `POST /api/admin/assinaturas/revogar` — corpo `{ "email": "aluno@exemplo.com" }`.

Toda concessão/revogação fica gravada em `eventos_pagamento` (gateway `manual`) para auditoria.

### 1.3 Ajustar certames manualmente (SQL)

Quando for preciso fixar os certames de uma assinatura específica (a concessão manual não define
certames; o admin "ajusta" depois):

```sql
BEGIN;

-- Remove a escolha atual da assinatura ativa.
DELETE FROM assinatura_certames WHERE assinatura_id = <ID_DA_ASSINATURA>;

-- Insere os certames corretos (Básico = 1; Plus = até 3).
INSERT INTO assinatura_certames (assinatura_id, concurso) VALUES
  (<ID_DA_ASSINATURA>, 'PM-AM');

COMMIT;
```

O acesso passa a valer na próxima requisição (o `AcessoService.certamesDe` lê a tabela a cada
consulta). Não é necessário reiniciar o app.

---

## 2. Desligar a feature flag de escopo em emergência

A regra de escopo por certame é controlada por `concurso.acesso.escopo-por-certame`
(env `ACESSO_ESCOPO_POR_CERTAME`, default `true`).

Para reverter **imediatamente** ao comportamento antigo (sem escopo — todo conteúdo visível,
como antes da V4) sem novo build:

1. No servidor, edite o `.env` (ou o ambiente do container):

   ```bash
   # comportamento antigo (sem escopo por certame)
   ACESSO_ESCOPO_POR_CERTAME=false
   ```

2. Reimplante **recriando** o container (não use `docker compose restart`, que não recarrega env):

   ```bash
   cd /root/concurso-am
   docker compose up -d app
   ```

3. Confirme:

   ```bash
   docker compose logs --tail=40 app
   # ou valide uma rota:
   curl -fsS https://$(grep -E '^DOMINIO=' .env | cut -d= -f2-)/api/planos >/dev/null && echo OK
   ```

Quando a emergência passar, volte `ACESSO_ESCOPO_POR_CERTAME=true` e reimplante da mesma forma.

> O gating do **Tutor de IA** não passa por essa flag: ele continua derivado do plano
> (`tutor_ia` + `cota_tutor_diaria`). Desligar o escopo **não** libera o Tutor para o Básico.

---

## 3. Deploy e como reverter

Desde 07/12/2026 a VM **não compila**: a cada push na `main`, o CI roda os testes e, se passarem,
o job `imagem` monta a imagem ARM e publica em `ghcr.io/rafaelb1451/concurso-am:<sha>` (pública,
como o repositório). O `scripts/deploy.sh` espera essa imagem do commit de `origin/main` (até
20 min; o CI leva ~10), só então avança o código e troca o container. Se a imagem não vier
(testes falharam), ele **aborta sem tocar em nada** e aponta o link do Actions.

- `./scripts/deploy.sh --local` compila na VM como antes (GitHub fora do ar, hotfix urgente).
- O Client ID do Google do build vem da variável de repositório `VITE_GOOGLE_CLIENT_ID`
  (Settings → Secrets and variables → Actions → Variables). Trocou no `.env`, troque lá também.
- `Dockerfile` (build completo, usado no `--local`) e `Dockerfile.ci` (só o runtime) precisam ter o
  mesmo estágio final.

`scripts/deploy.sh` já guarda a imagem anterior como `qb-concurso:rollback` **antes** do build e,
se o healthcheck falhar (~120s), ele mesmo restaura a imagem anterior e sobe o app de volta.

### 3.1 Rollback automático (já embutido no deploy)

Se o deploy falhar no healthcheck, o script imprime `ERRO: app não ficou healthy` e executa:

```bash
docker tag qb-concurso:rollback qb-concurso:latest
docker compose up -d app
```

Apenas acompanhe o log do deploy.

### 3.2 Rollback manual

```bash
cd /root/concurso-am
docker tag qb-concurso:rollback qb-concurso:latest
docker compose up -d app
docker compose logs --tail=80 app
```

Confirme o healthcheck:

```bash
docker inspect -f '{{.State.Health.Status}}' "$(docker compose ps -q app)"
```

---

## 4. Auditoria de acessos (`acessos_auditoria`)

A tabela registra permissões e negativas relevantes (certame fora do plano, tutor bloqueado/cota,
troca de certames). Ela **não** guarda conteúdo sensível — apenas quem, de onde, o recurso e o motivo.

```sql
-- Negativas de certame nas últimas 24h
SELECT criada_em, usuario_id, concurso, motivo, ip
FROM acessos_auditoria
WHERE recurso = 'certame' AND permitido = false
  AND criada_em >= now() - interval '24 hours'
ORDER BY criada_em DESC;

-- Tutor bloqueado (plano sem tutor ou cota) nas últimas 24h
SELECT criada_em, usuario_id, motivo, ip
FROM acessos_auditoria
WHERE recurso = 'tutor' AND permitido = false
  AND criada_em >= now() - interval '24 hours'
ORDER BY criada_em DESC;

-- Troca de certames de um usuário (permitida uma vez por ciclo)
SELECT criada_em, concurso, permitido, motivo
FROM acessos_auditoria
WHERE usuario_id = <ID_DO_USUARIO> AND recurso = 'troca-certames'
ORDER BY criada_em DESC;

-- Volume por recurso (para dimensionar bloqueios indevidos)
SELECT recurso, permitido, count(*)
FROM acessos_auditoria
WHERE criada_em >= now() - interval '7 days'
GROUP BY recurso, permitido
ORDER BY recurso, permitido;
```

> Lembrete LGPD: a exclusão da conta (`DELETE /api/conta`) apaga também a trilha de auditoria do
> usuário (`acessos_auditoria.deleteByUsuarioId`). Veja `docs/lgpd.md`.

---

## 5. Monitoramento diário da produção

Três camadas, cada uma cobrindo a falha que a anterior não vê:

| Camada | Onde roda | Pega | Avisa |
|---|---|---|---|
| `scripts/vigia.sh` (a cada 5 min) | cron da VM | app travado/fora do ar | e-mail **na hora** ao reiniciar o app (3 falhas = 15 min) e outro quando volta |
| `scripts/saude-diaria.sh` (07:00 de Brasília) | cron da VM | disco, memória, backup, certificado, erros, 5xx, uso, pagamento | e-mail diário com semáforo |
| Monitor externo (UptimeRobot + Healthchecks.io) | fora da VM | **VM inteira fora**, rede, Caddy, cron morto | e-mail/app do serviço |

Os e-mails saem pelo SMTP do `.env` (o mesmo do app) via `scripts/enviar-alerta.sh`. Destino:
`ALERTA_EMAIL`, senão `SUPORTE_EMAIL`, senão `SMTP_FROM` (`contato@qbconcurso.com.br` (era `.online`; o domínio do site precisa ter a caixa configurada)). A
senha do SMTP chega ao `curl` pela entrada padrão — não aparece em `ps` nem em log. Logs locais em
`/root/backups/{vigia,saude,prune}.log`.

### 5.1 Crons da VM (`sudo crontab -l`)

```cron
10 3 * * *   /root/concurso-am/scripts/backup-postgres.sh >> /root/backups/backup.log 2>&1
*/5 * * * *  /root/concurso-am/scripts/vigia.sh >> /root/backups/vigia.log 2>&1
30 4 * * 0   /root/concurso-am/scripts/testar-restore.sh >> /root/backups/restore.log 2>&1
0 10 * * *   /root/concurso-am/scripts/saude-diaria.sh >> /root/backups/saude.log 2>&1
0 5 * * 0    /root/concurso-am/scripts/limpar-docker.sh >> /root/backups/prune.log 2>&1
40 3 * * *   /root/concurso-am/scripts/backup-externo.sh >> /root/backups/externo.log 2>&1
50 4 * * 0   /root/concurso-am/scripts/backup-externo.sh --testar >> /root/backups/externo.log 2>&1
```

A VM roda em **UTC** (10:00 UTC = 07:00 de Brasília). O antigo `docker image prune -af` mensal saiu:
ele apagava a `qb-concurso:rollback` (nenhum container a usa) e deixava o deploy sem rollback.

Rodar o relatório na mão, sem enviar: `sudo /root/concurso-am/scripts/saude-diaria.sh --sem-enviar`.

### 5.2 O que cada item do relatório significa e o que fazer

| Item | ATENÇÃO / CRÍTICO quando | O que fazer |
|---|---|---|
| Status do app | CRÍTICO: `/api/publico/status` não responde ou `ok=false`. ATENÇÃO: falta e-mail, pagamento, token do webhook ou Google, ou pagamento fora de `producao` | `docker compose ps`, `docker compose logs --tail=200 app`; conferir o `.env` e recriar com `docker compose up -d app` (restart não relê o `.env`) |
| Disco `/` | ATENÇÃO ≥ 80%, CRÍTICO ≥ 90% | `sudo scripts/limpar-docker.sh`; ver `docker system df`; logs em `/root/backups` |
| Memória | ATENÇÃO < 10% disponível, CRÍTICO < 5% | `docker stats --no-stream`; a VM não tem swap |
| CPU (24 h) | ATENÇÃO: média ≥ 50% ou ≥ 1 h acima de 90%; CRÍTICO: média ≥ 80% | vem do `sysstat` (amostras de 10 min). Pico de ~25–35% na hora do deploy é a compilação; média alta fora de deploy = hora de subir OCPU (ver 5.5) |
| Memória (24 h) | ATENÇÃO: mínimo < 10% disponível; CRÍTICO < 5% | idem; sem swap, faltar memória = OOM killer derrubando app ou banco |
| Containers | CRÍTICO: parado, `unhealthy` ou morto por falta de memória. ATENÇÃO: reinícios pelo Docker | logs do container; "no ar há 0 h" no app é normal depois de deploy |
| Vigia (24 h) | ATENÇÃO: o vigia reiniciou o app ou > 2 falhas | ver o e-mail do incidente e `/root/backups/vigia.log` |
| Erros no log do app | ATENÇÃO ≥ 1 linha `ERROR`, CRÍTICO ≥ 50 | o relatório lista as 5 mensagens mais frequentes; o log zera a cada deploy |
| Respostas 5xx | 500/504 (erro do app): ATENÇÃO ≥ 10, CRÍTICO ≥ 50 e ≥ 5%. 502/503 (app fora): ATENÇÃO > 5 minutos distintos, CRÍTICO > 15 | um deploy gera 502 em ~1–2 minutos — isso é esperado e fica OK |
| Backup | CRÍTICO: último dump > 26 h ou < 100 KB | `sudo scripts/backup-postgres.sh`; ver `/root/backups/backup.log` |
| Teste de restauração | CRÍTICO: última execução falhou. ATENÇÃO: > 8 dias sem rodar | `sudo scripts/testar-restore.sh` |
| Cópia externa | ATENÇÃO: não configurada. CRÍTICO: falhou ou > 26 h sem enviar | `sudo scripts/backup-externo.sh`; ver `/root/backups/externo.log` e §6 |
| Certificado TLS | ATENÇÃO < 20 dias, CRÍTICO < 7 | o Caddy renova a ~30 dias do fim; se não renovou: `docker compose logs caddy \| grep -i acme`, portas 80/443 abertas na Oracle |
| Assinaturas | ATENÇÃO: alguma `EM_ATRASO` | só informativo; eventos do dia vêm de `eventos_pagamento` |

### 5.3 Monitor externo (dead-man switch) — configuração única, feita pelo dono da conta

Se a VM cair inteira, nenhum cron dela avisa ninguém. Por isso dois serviços gratuitos de fora:

**A. UptimeRobot — site fora do ar (verifica a cada 5 min)**

1. Criar conta em https://uptimerobot.com (plano Free) com o e-mail que deve receber o alerta.
2. *Add New Monitor* → tipo **Keyword**.
3. URL: `https://qbconcurso.com.br/api/publico/status` · Keyword: `"ok":true` · alertar quando a
   palavra **não existir** (*Keyword Not Exists*). Intervalo: 5 minutos.
4. *Alert contacts*: o e-mail (e, se quiser, o app do UptimeRobot no celular).
5. Opcional: um segundo monitor tipo **HTTP(s)** em `https://qbconcurso.com.br/` e o aviso de
   expiração de SSL (*SSL expiry reminder*).

Isso cobre: VM desligada, rede da Oracle, Caddy parado, certificado inválido e banco fora.

**B. Healthchecks.io — o relatório diário parou de rodar**

1. Criar conta em https://healthchecks.io (plano Hobbyist, grátis).
2. *Add Check* → nome `qb-saude-diaria`, *Schedule* tipo **Cron**: `0 10 * * *`, fuso **UTC**,
   *Grace Time* **2 horas**.
3. Copiar a *ping URL* (`https://hc-ping.com/<uuid>`) e gravar no `.env` da VM (é um segredo: quem
   tem a URL consegue "pingar"):

   ```bash
   sudo bash -c 'echo "HC_PING_URL=https://hc-ping.com/<uuid>" >> /root/concurso-am/.env'
   ```

   Não precisa recriar o app: só o `saude-diaria.sh` lê essa variável.
4. Testar: `sudo /root/concurso-am/scripts/saude-diaria.sh` → o check fica verde em segundos.

O script pinga no fim de cada execução; se o resultado for CRÍTICO ele pinga `/fail` (o
Healthchecks avisa na hora). Se a VM, o cron ou o SMTP morrerem, o ping não chega e o Healthchecks
manda e-mail depois das 2 h de tolerância — é o "relatório que não chegou".

### 5.4 Disco do Docker

Cada deploy deixa ~1 GB de build cache e imagem órfã (em 06/12/2026: 29 GB de cache e 19 GB de
imagens recuperáveis, disco em 77%). `scripts/limpar-docker.sh` roda no fim de todo deploy bem
sucedido e no cron semanal: `docker builder prune --keep-storage 5GB` + `docker image prune`
(só imagens `<none>`). **Nunca** `docker image prune -a` nem `docker system prune --volumes`: o
primeiro apaga a imagem de rollback, o segundo apaga o banco.

### 5.5 Capacidade da VM (retrato de 07/12/2026)

`VM.Standard.A2.Flex` (Ampere ARM), **0,5 OCPU = 1 vCPU**, **6 GB** de RAM, sem swap, rede 0,5 Gbps,
disco de 45 GB, **2 GB de swap** (`/swapfile`, `vm.swappiness=10`, desde 07/12/2026). Uso real: CPU média ~2% (pico ~25–35% nos deploys), ~1,5 GB de RAM usados
(app ~370 MB, Postgres ~200 MB, Caddy ~30 MB), disco 22% depois da limpeza, banco 28 MB,
~3 mil requisições/dia. Folga grande para o tráfego de hoje.

O primeiro limite a chegar é a **CPU única**. O build saiu da VM (vai pelo CI, §3), então ela só
atende tráfego. Sinais de que é hora de crescer: o item
"CPU (24 h)" em ATENÇÃO fora de dia de deploy, ou tempo de resposta subindo. Na Oracle, Flex muda de
OCPU/memória pelo console (*Edit shape*) com um reboot.

**Teto de memória por container** (`mem_limit` no `docker-compose.yml`): app 2 GB (a JVM usa 75%
disso como heap, ~1,5 GB), Postgres 1 GB, Caddy 256 MB. Um vazamento no app passa a matar e
reiniciar só o app, em vez de a VM inteira ficar sem memória. Se o relatório mostrar o app morto
por falta de memória ("OOM"), suba o `mem_limit` dele antes de procurar bug.

---

## 6. Cópia externa dos backups (Backblaze B2)

O `backup-postgres.sh` grava os dumps só no disco da VM. Se a VM ou a conta Oracle se perderem, os
backups vão junto. O `scripts/backup-externo.sh` (cron 03:40 UTC) pega o dump do dia, **criptografa
com GPG (AES-256)** e envia para um bucket do Backblaze B2. O provedor só vê bytes cifrados. Todo
domingo (04:50 UTC) o mesmo script, com `--testar`, baixa a cópia mais recente, decifra e confere
com `pg_restore --list`. O relatório diário tem o item "Cópia externa".

**A senha do GPG** (`BACKUP_EXT_SENHA` no `.env` da VM) também fica em
`~/qb-backups/senha-backup-externo.txt` na máquina local. **Guarde-a também num gerenciador de
senhas**: sem ela, as cópias externas não servem para nada.

### 6.1 Criar o bucket (uma vez, pelo dono da conta)

1. Criar conta em https://www.backblaze.com/sign-up/cloud-storage (10 GB grátis, sem cartão).
2. *Buckets* → *Create a Bucket*: nome único (ex.: `qb-backups-` + algo aleatório), **Private**,
   *Default Encryption* **Enable**, *Object Lock* **Enable**.
3. No bucket criado: *Object Lock* → *Default retention* **Governance**, **30 dias**. Assim nenhum
   arquivo pode ser apagado por 30 dias, nem por quem roubar a chave da VM.
4. *Lifecycle Settings* → *Use custom lifecycle rules*: prefixo `qb/`, *days from uploading to
   hiding* **90**, *days from hiding to deleting* **1**. Mantém ~90 dias (~220 MB).
5. *Application Keys* → *Add a New Application Key*: nome `qb-vm`, acesso **só a esse bucket**,
   *Type of Access* **Read and Write**. Copie o `keyID` e o `applicationKey` (só aparece uma vez).

### 6.2 Configurar na VM

```bash
sudo bash -c 'cat >> /root/concurso-am/.env <<EOF
BACKUP_EXT_TIPO=b2
BACKUP_EXT_ID=<keyID>
BACKUP_EXT_CHAVE=<applicationKey>
BACKUP_EXT_BUCKET=<nome-do-bucket>
EOF'
sudo /root/concurso-am/scripts/backup-externo.sh && sudo /root/concurso-am/scripts/backup-externo.sh --testar
```

Crons (já listados em §5.1):

```cron
40 3 * * *  /root/concurso-am/scripts/backup-externo.sh >> /root/backups/externo.log 2>&1
50 4 * * 0  /root/concurso-am/scripts/backup-externo.sh --testar >> /root/backups/externo.log 2>&1
```

### 6.3 Restaurar a partir da cópia externa (VM perdida)

Numa máquina com `rclone`, `gpg` e Postgres 16:

```bash
export RCLONE_CONFIG_QBEXT_TYPE=b2 RCLONE_CONFIG_QBEXT_ACCOUNT=<keyID> RCLONE_CONFIG_QBEXT_KEY=<applicationKey>
rclone lsf qbext:<bucket>/qb | sort | tail -3          # escolha o arquivo
rclone copyto qbext:<bucket>/qb/<arquivo>.dump.gpg ./qb.dump.gpg
gpg --decrypt --output qb.dump qb.dump.gpg             # pede a senha (BACKUP_EXT_SENHA)
createdb -U qb qb && pg_restore -U qb -d qb --no-owner qb.dump
```

Depois, subir a VM nova com `scripts/deploy-fresh.sh`, apontando para esse banco restaurado.
