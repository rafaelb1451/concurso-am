# Auditoria técnica — QB Concurso

**Data:** 30/11/2026 · **Commit:** `463bbf7` (branch `main`) · **Ambiente de produção:** https://qbconcurso.com.br

**Escopo:** todo o repositório `concurso-am` — backend, frontend, banco/migrations, integrações
externas (Asaas, SMTP, DeepSeek, Google), scripts de deploy e documentação. A auditoria foi feita
por leitura de código + execução das suítes + testes de HTTP contra o site no ar.

---

## 1. Resumo executivo

O sistema está **funcionalmente completo** e com boa base de testes (140 testes de backend,
56 de frontend, 8 arquivos de E2E). As proteções que importam para um SaaS de conteúdo existem:
senha com hash, token de sessão guardado como hash, OAuth do Google validado no servidor, webhook
de pagamento com token e idempotência, migrations versionadas e HTTPS com cabeçalhos de segurança.

Os riscos reais **não são de código**, são de operação: deploy sem CI, backup não agendado,
monitoramento ausente e um script de deploy que — em uma versão anterior — **zerava a chave do
Asaas** no `.env` (causa do incidente de 30/11). Esse bug está corrigido e agora existe um endpoint
público de diagnóstico que teria apontado o problema em 5 segundos.

**Nota geral:** o produto está pronto para uso controlado. Para produção com vendas reais, os itens
P0 e P1 da seção 9 devem ser tratados.

---

## 2. Inventário técnico

| Item | Valor |
|---|---|
| Backend | Java 21 · Spring Boot **4.0.9** · JPA · Validation · Flyway · Mail · OpenPDF |
| Frontend | React **19.3.1** · Vite **8.3.8** · TypeScript 5.9.3 · Tailwind 4.3.5 · Vitest 5 · Playwright |
| Banco (dev) | H2 em arquivo (`backend/data/concurso`) |
| Banco (prod) | PostgreSQL 16 (serviço `db` no Compose) |
| Nº de tabelas | 12 na `V1` + evoluções em `V2`–`V5` |
| Migrations | `V1__schema_inicial`, `V2__materiais_estudo`, `V3__tutor_cache`, `V4__acesso_por_certame`, `V5__precos_planos` |
| Código backend | 86 arquivos Java (≈9.900 linhas) + 27 de teste (≈3.800 linhas) |
| Código frontend | 42 arquivos TS/TSX/CSS (≈10.700 linhas) + 8 de E2E |
| Endpoints | 48 |
| Lotes de questões | 26 arquivos em `backend/lotes` |
| Commits | 143 |
| Deploy | Docker Compose (db + app + Caddy) em Oracle Cloud ARM |

---

## 3. Arquitetura

```
navegador
   │ HTTPS (Caddy: TLS automático + CSP/HSTS/nosniff)
   ▼
Spring Boot 4 (container read-only, usuário não-root, cap_drop ALL)
   ├── AuthInterceptor (Bearer opaco; sessão 30 dias com hash no banco)
   ├── API /api/**            conteúdo, contas, assinatura, admin
   ├── /api/publico/**        landing, prática grátis, status (sem login)
   ├── /api/webhooks/asaas    público, autenticado por header asaas-access-token
   ├── PostgreSQL 16          Flyway aplica migrations; Hibernate só valida
   ├── Asaas                  checkout hospedado + webhook idempotente
   ├── SMTP (UOL)             verificação de e-mail, reset, troca de e-mail
   ├── Google Identity        login por ID token (RS256, JWKS, email_verified)
   └── DeepSeek               tutor com contexto da questão
```

**Fluxo de pagamento:** `POST /api/assinatura/checkout` cria checkout no Asaas e grava a assinatura
como `PENDENTE` → o Asaas redireciona o aluno para a página hospedada → **somente o webhook** muda
o estado (`PAYMENT_CONFIRMED/RECEIVED` → `ATIVA`). Idempotência por `(gateway, gateway_event_id)`
único + consulta prévia. O banco nunca recebe dado de cartão.

**Fluxo de acesso:** `AcessoService` resolve o plano efetivo (FREE/BASICO/PLUS), aplica limite
diário do FREE (derivado de `attempts` do dia) e escopo por certame.

---

## 4. Segurança

### 4.1 O que está correto (com evidência)

| Controle | Evidência |
|---|---|
| Senha com hash forte | `SenhaHash` (PBKDF2) |
| Token de sessão nunca em claro no banco | `AuthService.novaSessao()` grava `hashToken(...)` |
| Login Google validado no servidor | `GoogleTokenVerifier`: assinatura JWKS, `iss`, `aud`, `exp`, `iat`, `email_verified`, recusa `alg != RS256` e `alg=none` |
| Vínculo de identidade por `sub` | `IdentidadeExterna` com único `(provider, provider_subject)`; vínculo com conta local só se o e-mail dela já foi confirmado |
| Webhook autenticado | `asaas-access-token` comparado com `MessageDigest.isEqual` (tempo constante); sem token → **401 sempre** |
| Idempotência | `EventoPagamento` com única `(gateway, gateway_event_id)` + verificação prévia |
| Erro de provedor externo não vaza | `DeepSeekService` e `AsaasGateway` registram detalhe no log e devolvem mensagem genérica |
| Cabeçalhos de segurança | `Caddyfile`: CSP, HSTS, `X-Content-Type-Options`, `X-Frame-Options: DENY`, `Referrer-Policy`, `Permissions-Policy` |
| Container endurecido | Dockerfile: não-root, `read_only`, `tmpfs /tmp`, `cap_drop: ALL`, `no-new-privileges` |
| Banco não exposto | Compose sem `ports` no `db`; em dev o override publica só em `127.0.0.1:5433` |
| Migrations + validate | `FLYWAY_ENABLED=true` + `DDL_AUTO=validate` no perfil prod |
| LGPD | `GET /api/usuario/dados` (exportação), `POST /api/usuario/excluir`, consentimento com data |
| Rate limit em rotas sensíveis | cadastro, login, reset, chat, admin (ver 4.2, item 4) |
| Segredos fora do git | `.env`, `backend/segredos/`, `*.key` ignorados; verificado por `git grep` |

### 4.2 Achados

#### ALTO

**A1 — Script de deploy zerava a chave do Asaas (corrigido em `463bbf7`)**
`deploy-fresh.sh` escrevia `ASAAS_API_KEY`/`ASAAS_BASE_URL`/`ASAAS_WEBHOOK_TOKEN` no heredoc e, 15
linhas depois, reescrevia os mesmos nomes vazios. A última ocorrência vencia: a VM subiu com chave
vazia, base de sandbox e token vazio. **Impacto:** checkout indisponível e webhook recusando tudo.
**Mitigação aplicada:** bloco duplicado removido, validação do `.env` no script (chave única, não
vazia, coerência sandbox×produção) e endpoint de diagnóstico.

**A2 — Token de sessão em `localStorage`**
O SPA guarda o token em `localStorage` (`qb_token`). Um XSS bem-sucedido leria a sessão.
O React escapa HTML e não há `dangerouslySetInnerHTML`, então a superfície é pequena — mas a defesa
correta é **cookie `HttpOnly` + `SameSite=Lax`** (a API é mesma origem). **Prioridade:** P1.

**A3 — Sem monitoramento nem alerta**
O `HEALTHCHECK` do container existe, mas ninguém é avisado se o app cair, se o disco encher ou se o
Postgres parar. **Recomendação:** `uptime-kuma`/`healthchecks.io` apontando para
`/api/publico/status`, alarme de disco e de memória na VM. **Prioridade:** P0 (operação).

**A4 — Backup existe mas não é automático**
`scripts/backup-postgres.sh` faz o dump, porém não há cron. Além disso **nunca testamos um restore**.
**Recomendação:** cron diário + retenção 7 dias + um restore de teste por mês. **Prioridade:** P0.

#### MÉDIO

**M1 — `RateLimiter` é global por processo**
A chave do limitador é o nome do endpoint (`chat`, `cadastro`…), não o usuário/IP. Com mais de um
usuário simultâneo, um pode consumir a cota do outro. **Recomendação:** chave por `usuarioId` (ou
IP nas rotas públicas) + limite distribuído quando houver mais de uma instância. **Prioridade:** P1.

**M2 — Sem verificação ativa da configuração externa**
`pagamentoConfigurado` e `emailConfigurado` só dizem se as variáveis existem, não se funcionam.
Um teste real (saldo do Asaas / envio de teste) é manual. **Mitigação parcial aplicada:**
`/api/publico/status` + linha `DIAGNOSTICO` no boot. **Prioridade:** P2.

**M3 — Cadastro falha inteiro (503) quando o SMTP está mal configurado**
Comportamento atual: se o SMTP existe mas recusa, o cadastro não conclui e o usuário vê 503. É
seguro (não cria conta sem verificação), mas é frágil na operação. **Recomendação:** opção
`CONTA_VERIFICACAO_OBRIGATORIA=false` para nascer verificado quando o e-mail estiver pausado, e
mensagem mais clara ao usuário. **Prioridade:** P2.

**M4 — Sem MFA e sem limite por IP no login**
O bloqueio é por conta (5 tentativas / 15 min), o que deixa espaço para *password spraying* em
muitas contas. **Recomendação:** limite por IP nos endpoints de autenticação. **Prioridade:** P2.

**M5 — Sem CI/CD**
As 140+56 verificações rodam manualmente. Nada impede um commit quebrado chegar em produção (e o
deploy é manual). **Recomendação:** GitHub Actions com `mvn test` + `vitest` + build da imagem.
**Prioridade:** P1.

#### BAIXO

- **B1 — Endpoint de status é público.** Não vaza segredo (há teste garantindo isso), mas informa se
  o pagamento está configurado. Aceitável; se incomodar, mover para `/api/admin/status`.
- **B2 — Sem varredura de dependências no build.** `mvn`/`npm audit` não rodam automaticamente.
- **B3 — CSP com `'unsafe-inline'` em `style-src`.** Necessário pelo Tailwind/inline styles do React.
- **B4 — Um único host.** App + banco + proxy na mesma VM: qualquer manutenção derruba o serviço.

---

## 5. Qualidade e testes

| Suíte | Resultado |
|---|---|
| Backend (JUnit 5 + Mockito) | **140 verdes** |
| Frontend (Vitest) | **56 verdes** |
| E2E (Playwright) | 8 arquivos (execução manual) |
| Smoke tests operacionais | `tools/teste-*.py` (contas, pagamento, limite, postgres, prática grátis) |

Cobertura por área crítica: autenticação (login, bloqueio, verificação, reset, reautenticação
Google), pagamento (idempotência, token inválido, transições de estado, carência, cancelamento),
acesso (limite FREE, escopo por certame, admin), SEO, materiais e tutor.

**Lacunas de teste:** restore de backup, envio real de e-mail, webhook real ponta a ponta (precisa
de URL pública + pagamento no sandbox).

---

## 6. Dados e migrations

- `V1` é o baseline real (pg_dump do schema validado no Postgres 16); `V2`–`V5` evoluíram o modelo.
- `ddl-auto: validate` em produção: divergência de entidade × schema falha no boot (desejável).
- Banco de questões: **26 lotes** em `backend/lotes`; `tools/consolidar-seed.py` regenera o seed.
- Correções de deduplicação por hash de enunciado normalizado.

---

## 7. Operação

| Procedimento | Como |
|---|---|
| Deploy | `sudo ./scripts/deploy.sh` (backup → build → recreate → healthcheck → rollback automático) |
| Primeiro deploy | `sudo ./scripts/deploy-fresh.sh` com as variáveis de ambiente definidas |
| Diagnóstico | `GET https://qbconcurso.com.br/api/publico/status` + `docker compose logs app \| grep DIAGNOSTICO` |
| Rollback | automático no `deploy.sh` (imagem `qb-concurso:rollback`) |
| Backup | `scripts/backup-postgres.sh` (manual hoje) |
| Restart de config | `docker compose up -d --force-recreate app` (nunca `restart`: não recarrega `.env`) |

**Armadilhas conhecidas** (documentadas no `AGENTS.md`): nunca usar `basic_auth` no Caddy (conflita
com o `Authorization: Bearer`); healthcheck deve bater em rota pública; Flyway só no perfil prod;
valores com `$` no `.env` precisam de aspas simples.

---

## 8. Dependências de terceiros

| Serviço | Uso | Risco principal |
|---|---|---|
| Asaas | pagamento | configuração de chave/ambiente e webhook |
| SMTP UOL | e-mail transacional | entrega e credenciais |
| Google Identity | login | Client ID e origens autorizadas |
| DeepSeek | tutor | custo por uso e limite de cota por plano |

---

## 9. Prioridades

| # | Ação | Severidade | Esforço |
|---|---|---|---|
| 1 | Agendar backup do Postgres + testar restore | P0 | 1h |
| 2 | Monitoramento externo apontando para `/api/publico/status` | P0 | 1h |
| 3 | Validar ponta a ponta: cadastro → checkout → webhook → acesso PRO | P0 | depende do deploy |
| 4 | Migrar sessão para cookie `HttpOnly` | P1 | 4h |
| 5 | Rate limit por usuário/IP | P1 | 3h |
| 6 | CI com testes + build (GitHub Actions) | P1 | 3h |
| 7 | Opção de conta verificada quando SMTP pausado | P2 | 2h |
| 8 | Limite por IP no login + avaliar MFA | P2 | 4h |
| 9 | Rodar `npm audit`/`mvn dependency-check` no CI | P2 | 2h |

---

## 10. Correções aplicadas nesta rodada

| Correção | Arquivo | Evidência |
|---|---|---|
| Remove bloco duplicado que zerava o Asaas | `scripts/deploy-fresh.sh` | commit `463bbf7` |
| Validação do `.env` no deploy (chave única, coerência sandbox×produção) | `scripts/deploy-fresh.sh` | este commit |
| Endpoint público de diagnóstico | `service/DiagnosticoService`, `PublicoController` | 2 testes novos |
| Linha `DIAGNOSTICO` no log de boot | `DiagnosticoService` | log do boot |
| Passa `SEO_BASE_URL` e `SMTP_AUTH` ao container | `docker-compose.yml` | — |
| Textos e docs alinhados ao Asaas (Mercado Pago removido) | frontend, SEO, docs | commit `101ad69` |
| Aviso correto: Run Command da OCI não suporta Ubuntu | `scripts/deploy-fresh.sh` | doc oficial |
