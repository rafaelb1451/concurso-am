# Referência do projeto (detalhes)

> Texto integral do antigo `AGENTS.md`, movido para cá em 09/12/2026 para o arquivo carregado em toda
> sessão ficar curto. Consulte a seção do assunto em que for mexer. Se algo aqui divergir do `AGENTS.md`
> ou do código, vale o código. Detalhe novo entra aqui; no `AGENTS.md`, só regra que se aplica sempre.


Plataforma de questões para os concursos de **Soldado PM-AM** e **Investigador PC-AM**, no estilo da
banca **FGV**. O nome é **QB de "Quebrando a Banca"** — não de "question bank".

Banco ativo (30/11/2026): **~3.260 questões** (09/12: 8.525 ativas no seed, com 1.239 de prova ainda sem comentário) — 1.992 de **prova oficial FGV** (29 cadernos, ainda
sem comentário) e 1.268 autorais comentadas. Números reais: `GET /api/publico/resumo`.

## Identidade visual

- **Logo:** monograma QB em selo azul-marinho com filete dourado (`frontend/src/Logo.tsx`, SVG).
- **Paleta:** base neutra quente (`ink-*`, pedra), primária azul-marinho (`brand-*`) e detalhe
  areia/dourado (`accent-*`). **Verde/vermelho são reservados ao feedback** (`ok-*`/`err-*`).
- **Tipografia:** Inter (fallback para a fonte do sistema).
- Classes de componente em `index.css`: `qb-card`, `qb-btn`, `qb-btn-ghost`, `qb-chip`, `qb-label`.

## Stack

| Camada | Tecnologia |
|---|---|
| Backend | Java 21 + Spring Boot **4.0.9** (REST, JPA, Validation) |
| Banco (dev) | H2 em arquivo (`backend/data/concurso`) |
| Banco (prod) | **PostgreSQL 16** (serviço `db` no compose) |
| Frontend | React 19 + TypeScript + Vite 8 + Tailwind v4 |
| Sessão | token opaco de 30 dias, `Authorization: Bearer`, guardado em `localStorage` |
| Deploy | Docker Compose + Caddy (HTTPS + basic auth) na Oracle Cloud |

## Como rodar (local)

```bash
# backend  -> :8080
cd backend
GOOGLE_CLIENT_ID=<client-id> mvn spring-boot:run

# frontend -> :5173 (proxy /api -> 8080)
cd frontend
npm install --ignore-scripts
npm run dev
```

Nesta máquina Windows o Maven não está no PATH:

```powershell
$env:JAVA_HOME = "C:\Program Files\Amazon Corretto\jdk21.0.8_9"
treino\tools\apache-maven-3.9.16\bin\mvn.cmd -s treino\tools\settings.xml -f concurso-am\backend\pom.xml package
```

**Não há `mvnw`** — o Maven vem da pasta `treino/tools`.

Na máquina Linux (desktop) o `mvn` do sistema usa o JDK 26 por padrão e falha com
"release version 21 not supported" — apontar para o 21:

```bash
cd backend && JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 mvn test
```

## Variáveis de ambiente

| Variável | Onde | Para que serve |
|---|---|---|
| `DEEPSEEK_API_KEY` | backend | chave do tutor (alternativa: `backend/segredos/deepseek.key`) |
| `GOOGLE_CLIENT_ID` | backend | audience do login Google; sem ela `/api/google` responde 503 |
| `VITE_GOOGLE_CLIENT_ID` | frontend (`.env.local`) | renderiza o botão do Google; sem ela o botão não aparece |
| `SMTP_HOST` / `SMTP_PORT` / `SMTP_USERNAME` / `SMTP_PASSWORD` / `SMTP_FROM` | backend | e-mail transacional (UOL). Sem SMTP completo a conta nasce verificada |
| `SUPORTE_EMAIL` | backend | caixa que recebe o "Falar com o suporte" da central de ajuda (padrão: `SMTP_FROM`) |
| `CONCURSO_APP_URL` | backend | URL pública (links de e-mail e callbacks do checkout; precisa ser https) |
| `ASAAS_API_KEY` / `ASAAS_CHAVE_ARQUIVO` | backend | chave da API do Asaas (dev: `backend/segredos/asaas.key`) |
| `ASAAS_BASE_URL` | backend | sandbox `https://api-sandbox.asaas.com/v3` ou produção `https://api.asaas.com/v3` |
| `ASAAS_WEBHOOK_TOKEN` | backend | token que o Asaas manda no header `asaas-access-token`; sem ele o webhook recusa tudo |
| `POSTGRES_*`, `DB_POOL_SIZE`, `DDL_AUTO`, `FLYWAY_ENABLED` | compose | banco de produção |
| `ALERTA_EMAIL` (opcional) | `.env` da VM | destino dos alertas de monitoramento (padrão: `SUPORTE_EMAIL`, depois `SMTP_FROM`) |
| `BACKUP_EXT_TIPO` / `_ID` / `_CHAVE` / `_BUCKET` / `_SENHA` | `.env` da VM | cópia externa criptografada dos backups (B2); a senha do GPG também fica fora da VM |
| `HC_PING_URL` (opcional) | `.env` da VM | ping do Healthchecks.io no fim do relatório diário (dead-man switch) |

`frontend/.env.example` é versionado; `frontend/.env.local` **não**.
Arquivos `.env.local` gravados com BOM (PowerShell 5.1 `Set-Content`) quebram o Vite — gravar sem BOM.

## Estrutura

```
backend/src/main/java/com/concurso
  domain/    Question, Attempt, Origem, Concursos, Usuario, Sessao, TokenConta,
             SessaoEstudo, IdentidadeExterna
  repo/      QuestionRepository, AttemptRepository, UsuarioRepository, SessaoRepository,
             TokenContaRepository, SessaoEstudoRepository, IdentidadeExternaRepository
  service/   QuestaoService, SimuladoService, ImportService, DeepSeekService, RateLimiter,
             AuthService, AuthException, SenhaHash, GoogleTokenVerifier, EmailService,
             DadosPessoaisService, EvolucaoService
  web/       ApiController, AuthController, TutorController, AuthInterceptor, WebConfig,
             ApiErrors, AcessoNegadoException, Dtos
  seed/      SeedLoader, QuestionPayload
backend/src/main/resources/
  seed-completo.json          ← 1.004 questões (gerado por tools/consolidar-seed.py)
  questoes.json               ← 24 questões de base (fallback do seed)
frontend/src/  App.tsx, Auth.tsx, GoogleBotao.tsx, ContaSeguranca.tsx, Evolucao.tsx,
               Fixacao.tsx, Simulado.tsx, PomodoroEstudo.tsx, Rascunho.tsx,
               MarcadorTexto.tsx, Logo.tsx, api.ts, index.css
```

## Modelo e regras

- `Question`: materia, assunto, enunciado, alternativas (coleção), `correta` (índice 0-based),
  explicacao, fundamento, dificuldade (1-3), origem (`PROVA` | `AUTORAL`), banca/ano/orgao/cargo,
  e `concursos` (PM-AM, PC-AM ou ambos).
- **Conteúdo comum leva as duas marcas**; matéria específica leva só a sua. Sem marcação no
  JSON, o `SeedLoader` assume os dois.
- `Attempt` = cada resposta dada; alimenta `/api/desempenho` e a evolução diária.
- O seed só roda com a tabela vazia — reiniciar não duplica.
- **Provas oficiais entram pelo `seed-extra.json`**, e toda questão precisa de `assunto` — sem ele o
  `ImportService` recusa em silêncio (foi assim que 2.033 questões de prova ficaram fora do banco até
  30/11). Depois de extrair um caderno, rodar nesta ordem:
  `node tools/limpar-rodape.mjs gravar` (rodapé/cabeçalho do PDF grudado na alternativa),
  `node tools/corrigir-colagem.mjs gravar` (palavras coladas pela extração) e
  `node tools/classificar-provas.mjs gravar` (matéria/assunto por palavra-chave + órgão/cargo/ano).
  O `RevisaoLoaderTest` importa os dois seeds e falha se qualquer questão for recusada.
- **Caderno novo no Linux** (sem PyMuPDF; usa `pdftotext`/`pdfinfo` do poppler):
  `tools/extrair/fgv-caderno.py` (caderno + gabarito -> lote; recorta as duas colunas por página,
  confere o número impresso com a ordem e escolhe a seção do gabarito pelo tipo) e
  `node tools/extrair/anexar-lote.mjs lote.json` (anexa sem duplicar e **sem reordenar** — as
  revisões referenciam questões do seed-extra pelo índice). Exemplo completo:
  `tools/extrair/policia-2026-11.sh`. PDFs baixados ficam fora do repositório.
  Segundo lote (06/12/2026, +887): PM-CE, PM-RJ, PM-PB, PM-SP (soldado 2022/24/25, sargento),
  CBM-RJ 2024, PC-RN delegado, SEJUSP-MG, SEAP-BA, guardas de Vitória e São José dos Campos e
  papiloscopista do AP — `tools/extrair/pm-guarda-2026-12.sh`. Cadernos de matéria composta
  ("Conhecimentos Gerais/Jurídicos", "Legislação") saem mal do `classificar-provas`: conferir
  matéria/assunto à mão antes de anexar. O `limpar-rodape` corta alternativa que cita "texto 3"
  e o `corrigir-colagem` às vezes quebra palavra longa ("intermunicipal idade"): rever o diff.
- **OAB e cadernos de professor (09/12/2026, +2.220 de prova, 981 já tratadas: 976 comentadas e 5 desativadas; faltam 1.239)**, para engordar as
  matérias fracas. Meta: 1.000 questões por matéria geral; as específicas de um estado ou município
  (História do Amazonas, legislação estadual) ficam de fora da meta.
  - 1ª fase da OAB, 29 exames do XVI ao 47º (1.563): `tools/extrair/oab-2026-12.sh` → `oab-filtrar.py`, que dá a
    matéria pela posição e tira as questões vencidas por mudança de lei (lista `EXCLUIR` e padrões).
    Do XVIII ao XXXIV o site só tem gabarito preliminar: as anuladas vêm dos comunicados e estão no 4º argumento do `.sh`.
    O certame é `OAB-<ano>`, e não `OAB`, porque 800 questões num código só abririam um certame à venda.
  - SEDUC-MT 2025, SEDUC-SP 2026 e SEE-MG 2023 (657): `tools/extrair/docencia-2026-12.sh` →
    `docencia-montar.py`. Legislação estadual e norma substituída (PNE 2014) ficam de fora.
    SEDUC-PA 2026 só tinha gabarito preliminar nessa data: extrair quando sair o definitivo.
  - `assuntos.py` classifica o assunto e `hifens.py` repõe o hífen perdido na quebra de linha.
- `tools/consolidar-seed.py` regenera o `seed-completo.json` a partir de `backend/lotes/*.json`.
  **Rodar de novo a cada lote novo.**
- **Só o `seed-extra.json` chega a um banco já populado (produção):** o `SeedExtraLoader` roda em
  todo boot e importa por hash de enunciado. Lote novo precisa ser anexado a ele também.
  Questão que o `ImportService` recusa (dificuldade fora de 1–3, alternativa vazia, enunciado
  curto) some em silêncio — só aparece como `WARN Seed extra:` no log.
- `node tools/relatorio-dificuldade.mjs [lote.json]` mede as "pistas" que deixam a questão fácil
  (alternativa correta mais longa, gabarito desequilibrado). Lote novo é reprovado acima de 25%.
  Em 30/11 o `seed-completo` estava com 53% de "correta mais longa" (esperado ao acaso: ~20%);
  depois das revisões, 29%. Sem argumentos, o relatório mede o banco **com as revisões aplicadas**.
- **Corrigir o `fundamento`** (artigo ou norma errada): `backend/revisoes/fundamentos.json` (`{ "e123": "texto" }`),
  sem tocar em alternativas; o enunciado se corrige em `enunciados-manuais.json` + `node tools/limpar-enunciados.mjs gravar`.
- **Revisar questão que já existe** (os seeds só inserem): `backend/revisoes/rev-NN.json` traz só
  as alternativas alteradas (`{"id": "c123", "alt": {"2": "..."}}`, `c` = seed-completo,
  `e` = seed-extra) e, opcionalmente, `explicacao`. `node tools/revisoes.mjs listar 30 0 c` mostra as
  piores; `node tools/revisoes.mjs montar` valida e gera `seed-revisoes.json`, que o `RevisaoLoader`
  aplica em todo boot. **A revisão nunca muda o gabarito nem a ordem** (as tentativas guardam o
  índice escolhido); o loader recusa e loga.
- **Etiquetas de certame em questões já existentes**: `node tools/mapear-certames.mjs` soma o certame
  (PM-AM, PC-AM, CREA-AM) a questões de outras provas cuja matéria está no edital (PM/PC: só FGV) e
  grava `seed-certames.json`; o `CertameLoader` aplica em todo boot e **só acrescenta**. Rodar de novo
  a cada lote novo. O `RevisaoLoaderTest` exige ≥ 1.000 questões ativas em cada um dos três.
- **Legislação do Sistema Confea/Crea (CREA-AM)**: `tools/extrair/crea-pdf.py` converte a coletânea
  "Questões Confea/Crea por norma" (provas de várias bancas, gabarito conferido contra a norma, não o
  oficial) em lote; 716 entraram no seed-extra em 01/12/2026. Atenção aos limites de coluna
  (`cargo`/`orgao` 80, `banca` 40): valor maior derruba o boot.
- **Nome de matéria unificado**: `backend/revisoes/unificar-materias.json` junta nomes da mesma
  disciplina ("Noções de Contabilidade", "Contabilidade de Custos" → "Contabilidade") e separa os que
  misturam duas ("Direito Penal e Processual Penal" → três, pelo assunto). Os seeds ficam como estão; o
  `montar` aplica por cima da reclassificação e o `RevisaoLoader` leva ao banco.
  `node tools/unificar-materias.mjs` mostra antes/depois. Assunto sem destino faz o `montar` falhar.
  Regra nova que mude tópico de edital precisa de migration para o progresso do aluno (ver `V14`), porque
  a chave é `slug(matéria)/slug(assunto)`. O simulado mantém as disciplinas do edital da PC-AM e sorteia
  entre as matérias do banco (`SimuladoService.FONTES`).
- **Tirar questão de circulação sem apagar**: coluna `questions.ativa` (V6). Listagens, simulado,
  prática grátis, contagens e SEO ignoram `ativa = false`; o histórico de tentativas continua
  válido. A lista fica em `backend/revisoes/desativar.json` (hoje: 293 questões geradas por modelo
  automático no seed-extra — 77 enunciados distintos — com distratores de outro assunto).
  Tirar uma questão do `seed-extra` **não** a tira da produção (os seeds só inserem): se ela já foi
  importada, o hash vai em `"hashes"` do mesmo arquivo (09/12/2026: 405 sobras dessas famílias).

- **Questão sem o material que cita** (texto-base "texto 1/2", figura, mapa, gráfico, tabela): a
  extração dos cadernos antigos não trouxe o texto compartilhado nem as imagens.
  `node tools/auditar-referencias.mjs` lista os suspeitos; os conferidos à mão ficam em
  `backend/revisoes/referencias-conferidas.json` e o CI (`--conferir`) falha se surgir caso novo.
  Sem o material, a questão vai para `desativar.json`; se o texto for recuperado do caderno oficial,
  ele entra em `backend/revisoes/textos-base.json` (texto + questões que o usam), o
  `limpar-enunciados.mjs` o põe antes do enunciado e o `montar` reativa a questão. Termos **sublinhados** perdem o destaque: o app
  mostra um aviso (`AvisoDestaque.tsx`).
- **Lixo de cabeçalho no enunciado** ("FGV Conhecimento", "CONCURSO PARA CABO…", "Cadete BM…"):
  `node tools/limpar-enunciados.mjs gravar` gera `backend/revisoes/enunciados.json`; o `montar` leva
  ao seed-revisoes e o `RevisaoLoader` troca o texto **sem mudar o hash**.
- **Lote autoral em texto**: escrever em `backend/lotes/fontes/*.txt` (blocos `---`, correta marcada
  `C*)`), converter com `node tools/extrair/texto-para-lote.mjs fonte.txt lote.json --materia M --banca B
  --concursos A,B`, passar no `relatorio-dificuldade.mjs` e anexar com `anexar-lote.mjs`. Os JSON ficam
  em `lotes/fontes/` (fora do glob do `consolidar-seed.py`). SUS e LDB (01/12/2026) entraram assim.
- **Catálogo de certames**: só aparece (seletor e venda) certame com material publicado. Etiqueta sem
  material (BANCO-GERAL, SEEC-RN...) fica só no "Todos". Lote com `concursos` vazio recebe BANCO-GERAL no
  `anexar-lote.mjs`: no importador, lista vazia vira PM-AM e PC-AM. O `RevisaoLoaderTest` exige ≥ 800
  questões ativas em todo certame que tem material.
- **Reportes de erro**: o aluno reporta pela questão (`POST /api/questoes/{id}/reportar`); o admin trata
  em Admin → "Reportes de erro" (`GET|POST /api/admin/reportes`). Tabela `reportes_questao` (V7); ao
  excluir a conta o reporte é anonimizado.

## Funil de conversão (Admin → "Funil de conversão")

- Etapas antes da conta vêm do navegador (`frontend/src/funil.ts` → `POST /api/publico/evento`,
  `FunilController`/`FunilService`, tabela `eventos_funil` da V11): `visita` (cabeçalho público),
  `pratica_iniciada`, `pratica_concluida`, `planos_visto`, `cadastro_aberto`, `checkout_iniciado`.
  Uma vez por sessão do navegador, com id **aleatório** de visitante no `localStorage` e origem
  (`utm_source` ou domínio de quem indicou). **Sem IP, sem e-mail, sem ligação com a conta**, sem
  ferramenta de terceiros; respeita Do Not Track/GPC; retenção de 180 dias (job diário 04:20).
  Tipo fora da lista ou visitante inválido é descartado em silêncio (sempre 204); 30/min por IP.
- Cadastro, checkout criado (assinatura não manual) e pagamento (`PAYMENT_CONFIRMED`/`RECEIVED`)
  saem das tabelas próprias. `GET /api/admin/funil?dias=7|30|90` (só admin). O relatório diário
  traz a linha "Funil (24 h)". Ao criar etapa nova: lista `TIPOS` no serviço + tipo em `funil.ts`.
  Política de privacidade já descreve a coleta (seção 4).
- **Por origem**: `origens` no resumo traz, para cada origem, os visitantes distintos em cada uma das 6
  etapas do navegador (`etapas`, por chave), com as 50 origens de mais visitas primeiro
  (`FunilService.MAX_ORIGENS`); o painel mostra em tabela, com a taxa sobre as visitas da mesma origem.
  A origem é a da sessão: quem volta depois por conta própria conta em "direto". Só `utm_source` é
  gravado, então cada anúncio usa a sua (`meta-c1`, `google-pm`). Cadastro e pagamento **não** têm
  origem, de propósito: ligar a origem à conta quebraria o que a política de privacidade promete.
- **Link de anúncio**: `/?aba=pratica&utm_source=...` abre a prática grátis direto para o visitante e
  registra a `visita` com a origem. O `?aba=pratica` fica no endereço até ele sair da tela (recarregar
  volta à prática); os UTM nunca são removidos. Logado, o parâmetro é ignorado. `/?aba=planos` continua
  valendo só para quem está logado.

## Celular (PWA) e dependências

- O site é instalável ("Adicionar à tela inicial"): `frontend/public/manifest.json` + ícones em
  `frontend/public/icons/` (gerados a partir do selo do `Logo`; `maskable` com margem de segurança).
  **Sem service worker** de propósito: nada de versão velha presa em cache depois de deploy.
  `start_url` leva `?utm_source=app`, então o funil separa quem abre pelo ícone.
- Dependabot (`.github/dependabot.yml`): PR semanal agrupado de patch/minor para Maven e npm; mensal
  para Actions e Docker. Alertas e correções de segurança automáticas ligados no repositório. O CI
  roda `npm audit --omit=dev --audit-level=high` no frontend.

## Planejamento de estudos (editais, cronograma, revisões)

Detalhes em `docs/planejamento-estudos.md`. Resumo:

- **Editais** (`editais.json` + `EditalSeeder`): um edital por certame; a árvore de tópicos sai do
  banco de questões do certame (matéria ≥ 10 questões, assunto ≥ 3) e é ressincronizada a cada boot.
  O seed **nunca inventa datas** (tudo nasce `A_CONFIRMAR`): situação/inscrições/prova são do admin.
- Progresso e revisões referenciam a **chave** do tópico (`slug(matéria)/slug(assunto)`), não o id.
- **Cronograma** não é gravado: `MotorCronograma` (classe pura, `MotorCronogramaTest`) recalcula a
  cada leitura a partir do plano, do progresso e das revisões. Revisões até 40% do dia; blocos de
  tópico 60% teoria/40% questões; modo semanal (rodízio ponderado) ou ciclo (sequência fixa).
- **Revisão espaçada**: marcar `ESTUDADO` agenda +1, +7 e +30 dias (`RevisaoEspacadaService`).
- Abas novas no app: **Hoje** (quem tem plano abre nela) e **Editais**. Lembrete por e-mail às 7h
  (opt-in no plano; `concurso.lembretes.habilitado`).
- CI em `.github/workflows/ci.yml` (backend, migrations no Postgres com `validate`, frontend).

## Modo de revisão (aba Revisão)

- O aluno vê as questões que já respondeu pelo resultado da **última** resposta (Errei, Acertei),
  as que marcou como **dúvida** (botão "Tive dúvida" na tela da questão, tabela `marcacoes_questao`)
  e as que **já errou alguma vez**; filtra por certame e matéria.
- `GET /api/revisao-questoes` (lista paginada + contagens) · `GET /api/revisao-questoes/{id}`
  (resposta do aluno, gabarito e comentário — **só para questão que ele já respondeu**, senão 404)
  · `PUT /api/questoes/{id}/duvida` · `POST /api/questoes/duvidas` (estado do botão na sessão)
  · `POST /api/revisao-questoes/refazer` (até 50, embaralhadas, sem gabarito; só ativas e do plano).
- Refazer e acertar tira a questão de "Errei" (vale a última resposta); o histórico continua.

## Central de ajuda (botão "Ajuda")

- `frontend/src/CentralAjuda.tsx`: botão flutuante em **todas as telas** (landing, prática grátis,
  tela de entrar e app logado — no celular logado ele sobe para não cobrir a barra de abas) que
  abre um `Sheet` com **Dúvidas frequentes** (lista `PERGUNTAS`, busca sem acento) e **Falar com o
  suporte**. Ao mudar regra de produto (limite, planos, abas), atualizar as respostas ali.
- Backend em `SuporteController`, sob `/api/publico/suporte` (o interceptor já libera
  `/api/publico/**`, então **não houve rota nova no interceptor**):
  `GET /api/publico/suporte` → `{envioDisponivel, email}` · `POST /api/publico/suporte/contato`
  `{nome?, email, assunto, mensagem, site}`.
- O e-mail vai em texto puro para `concurso.suporte.email` (`SUPORTE_EMAIL`, padrão `SMTP_FROM`; em produção é uma caixa pessoal e **nunca é exposta** — o `GET` e
  o `mailto:` mostram o `SMTP_FROM`) com
  `Reply-To` do aluno (`EmailService.contatoSuporte`). Logado (Bearer, ou cookie **com** `X-QB`), leva
  id, e-mail da conta e plano. Anti-abuso: 3/min por IP e por usuário (429), assunto ≤ 120 sem
  quebra de linha, mensagem 10–4.000, honeypot `site` (preenchido → 200 e descarta).
- Sem SMTP: `envioDisponivel=false`, o POST responde **503** e a tela mostra só o `mailto:`
  (fallback `contato@qbconcurso.com.br`; contato público em `concurso.site.contato-email` / `SITE_CONTATO_EMAIL`). Testes: `SuporteIntegrationTest`, `CentralAjuda.test.tsx`.

## Páginas legais e operação

- `frontend/public/termos.html` e `privacidade.html` (estáticas, linkadas no cadastro e no rodapé).
  **Falta**: razão social/CNPJ e endereço (Decreto 7.962/2013) e revisão por advogado.
- Servidor: backup diário (`scripts/backup-postgres.sh`, cron 03:10), teste semanal de restauração
  (`scripts/testar-restore.sh`), vigia a cada 5 min que reinicia o app travado (`scripts/vigia.sh`) e
  cópia fora da VM: `scripts/backup-externo.sh` (cron 03:40 UTC; GPG AES-256 + rclone para o Backblaze B2,
  teste de restauração semanal com `--testar`; `BACKUP_EXT_*` no `.env`; runbook §6) e, à mão,
  `scripts/puxar-backups.sh` (roda na máquina local).
- **Monitoramento** (detalhes e o que fazer em cada alerta: `docs/runbook.md` §5):
  `scripts/saude-diaria.sh` (cron 10:00 UTC = 07:00 de Brasília) manda por e-mail um relatório com
  semáforo OK/ATENÇÃO/CRÍTICO (status, disco, memória, CPU/memória das 24 h via sysstat, containers, vigia, ERROR do app, 5xx do Caddy,
  backup, restauração, certificado, banco, uso e assinaturas do dia; `--sem-enviar` só imprime);
  o `vigia.sh` manda e-mail na hora quando reinicia o app e quando ele volta. Envio por
  `scripts/enviar-alerta.sh` (SMTP do `.env`; destino `ALERTA_EMAIL` → `SUPORTE_EMAIL` → `SMTP_FROM`).
  Monitor de fora da VM: UptimeRobot (keyword `"ok":true` em `/api/publico/status`) e Healthchecks.io
  (`HC_PING_URL` no `.env`, pingado pelo relatório diário).
- **Deploy sem compilar na VM**: o job `imagem` do CI (só em push na `main`, depois dos testes) publica
  `ghcr.io/rafaelb1451/concurso-am:<sha>` para ARM a partir do `Dockerfile.ci`; o `deploy.sh` espera
  essa imagem e aborta sem trocar nada se ela não vier. `deploy.sh --local` compila na VM. Variável
  de repositório `VITE_GOOGLE_CLIENT_ID` alimenta o build. VM com 2 GB de swap e `mem_limit` por
  container (app 2g, db 1g, caddy 256m). Detalhes: `docs/runbook.md` §3 e §5.5.
- **Disco do Docker**: `scripts/limpar-docker.sh` (fim de todo deploy + cron semanal) limpa build cache
  acima de 5 GB e imagens `<none>`. **Nunca `docker image prune -a`**: apaga a `qb-concurso:rollback`.

## Banco e migrations

| Ambiente | Banco | Schema |
|---|---|---|
| dev (esta máquina) | H2 em arquivo (`backend/data/concurso`) | `ddl-auto: update` |
| dev com Postgres | serviço `db` do compose, via `docker-compose.dev.yml` | Flyway + `validate` |
| produção | PostgreSQL 16 | Flyway + `validate` |

- **Migrations em** `backend/src/main/resources/db/migration/`: `V1` (baseline real, pg_dump do
  schema validado no Postgres 16), `V2` (materiais de estudo), `V3` (cache do tutor),
  `V4` (acesso por certame), `V5` (preços dos planos), `V6` (`questions.ativa`), `V7` (`reportes_questao`) e
  `V8` (planejamento de estudos: editais, tópicos, progresso, plano, revisões) e `V9`
  (`marcacoes_questao`: "tive dúvida") e `V10` (índices de attempts e sessões por aluno e data) e `V11`
  (`eventos_funil`: funil de conversão anônimo), `V12` (`assinaturas.lembrete_checkout_em`) e `V13`
  (limite do FREE: 10 questões por dia). A `V1` foi provada em banco vazio com
  `ddl-auto=validate` e seed carregando.
- **Validado de verdade** (não por suposição): as queries nativas rodam no Postgres —
  `findTopicCounts` com parâmetro nulo, `findMateriaStats` (`SUM CASE WHEN` + `GROUP BY`),
  `findEvolucaoDiaria` (`CAST(criada_em AS DATE)`) e `countByConcurso`.
- **Rodar local contra Postgres** (Docker Desktop, fora do sandbox do agente):

  ```powershell
  docker compose -f docker-compose.yml -f docker-compose.dev.yml up -d db
  # backend com SPRING_PROFILES_ACTIVE=prod, SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/qb,
  # FLYWAY_ENABLED=true, DDL_AUTO=validate e a senha do .env
  ```
- `docker-compose.dev.yml` publica o banco **só em 127.0.0.1:5433**; o compose de produção continua
  sem porta exposta.
- Smoke test completo: `python tools/teste-postgres.py` (roda contra qualquer backend ativo e cobre
  catálogo, contas, queries nativas, simulado, evolução e assinatura).

## Autenticação e contas

- Login por **e-mail/senha** (hash PBKDF2/bcrypt em `SenhaHash`) e por **Google**.
- Sessão: token aleatório de 32 bytes; o banco guarda **apenas o hash**. Validade 30 dias.
- Login com Google usa **ID token** (Google Identity Services) — **não há client secret**.
  `GoogleTokenVerifier` confere assinatura (JWKS com cache + rotação), `iss`, `aud`, `exp`,
  `iat` e `email_verified`; recusa `alg` diferente de RS256 e `alg=none`.
- Vínculo Google ↔ conta local: pela tabela `identidades_externas`, chave `(provider, sub)`.
  **Nunca pelo e-mail** — o vínculo com conta local existente só é feito se ela já confirmou o
  e-mail, senão qualquer um criaria uma conta com o e-mail alheio e assumiria o histórico.
- Conta criada pelo Google nasce verificada e **sem senha local** (`senha_hash` aceita nulo).
- Rotas públicas (POST): `/api/google`, `/api/cadastro`, `/api/login`, `/api/verificar-email`,
  `/api/reenviar-verificacao`, `/api/solicitar-reset`, `/api/resetar-senha`,
  `/api/usuario/confirmar-email`. **Todo o resto de `/api/**` exige sessão.**
- Primeiro usuário cadastrado vira **ADMIN**.
- Erros com status correto (`AuthException`): 401 credencial inválida, 403 e-mail não verificado,
  409 conflito de vínculo, 429 conta bloqueada (5 tentativas / 15 min), 503 Google sem configurar.

**Confirmação de identidade em ações sensíveis** (`excluir conta`, `alterar e-mail`):
- conta com senha local → exige a senha (`senha` no corpo);
- conta só-Google → exige um **ID token novo** (`credential` no corpo), validado pelo
  `GoogleTokenVerifier`, e o `sub` precisa pertencer a esta conta (403 se for de outra). Estar
  logado não basta: a sessão pode estar em um dispositivo esquecido.
- `GET /api/usuario` devolve `temSenha` para o frontend decidir qual confirmação pedir.
- Ao excluir a conta, `identidades_externas` também é apagado (senão o `sub` do Google ficaria
  órfão e nunca mais poderia ser usado).

## API

Conteúdo (exige sessão):
`GET /api/concursos` · `GET /api/topicos?concurso=` · `GET /api/questoes?concurso=&materia=&assunto=&quantidade=`
· `POST /api/questoes/{id}/responder` · `GET /api/desempenho?concurso=` · `GET /api/simulado`
· `POST /api/simulado/corrigir` · `POST /api/importar` · `POST /api/explicacoes`
· `GET|POST /api/config/deepseek` · `POST /api/chat`

Contas:
`POST /api/cadastro` · `POST /api/login` · `POST /api/google` · `POST /api/logout`
· `GET /api/usuario` · `POST /api/verificar-email` · `POST /api/reenviar-verificacao`
· `POST /api/solicitar-reset` · `POST /api/resetar-senha` · `POST /api/usuario/alterar-email`
· `POST /api/usuario/confirmar-email` · `GET /api/usuario/dados` (LGPD) · `POST /api/usuario/excluir`

## Treino de discursiva (aba Discursiva)

Rotas autenticadas em `/api/discursiva/**`. Variáveis: `concurso.discursiva.free-por-semana` (padrão 2) e
`concurso.discursiva.arquivo` (padrão `classpath:seed-discursiva.json`). Detalhes em `docs/discursiva.md`.

## Tutor (aba Fixação)

`POST /api/chat` recebe `{mensagens, contexto}` e chama `https://api.deepseek.com/chat/completions`
(modelo `deepseek-chat`) com o contexto da questão atual — o tutor responde sobre ELA, não em
genérico. A chave é lida de `DEEPSEEK_API_KEY` ou do arquivo `backend/segredos/deepseek.key`
(ignorado pelo git). O prompt de sistema proíbe inventar artigo/súmula e mantém o foco em lei seca.
Limites: 20 mensagens de histórico, 4.000 caracteres por mensagem, 20 chamadas/minuto por processo.
Erro do provedor externo **nunca** volta para o cliente (vai para o log).

## Decisões de produto (não mudar sem combinar)

- **Banca alvo é FGV.** Não implementar multi-banca agora.
- **Questão autoral precisa de `fundamento`** (artigo de lei, súmula ou item do edital) e estilo
  FGV: texto-base curto, 5 alternativas, distratores plausíveis, pegadinha de absolutismo.
- **Procedência sempre visível** (`PROVA` vs `AUTORAL`).
- Questões de prova real devem vir de caderno oficial, com banca/ano/órgão atribuídos.
- **Gateway de pagamento: Asaas** (checkout hospedado, webhook com token). O Mercado Pago foi
  **removido** do projeto: só existe `AsaasGateway`, bean `@Primary`. Formas de pagamento:
  **Pix** (cobrança avulsa) e **cartão de crédito** (recorrente).
- Planos: **FREE** (10 questões/dia) · **BASICO** R$ 29,90/mês (ilimitado, 1 certame) ·
  **PLUS** R$ 59,90/mês (3 certames + tutor de IA com cota diária).
- Contas de usuário: Cookie/JWT — decisão tomada foi **token Bearer em localStorage** (simples para
  SPA mesma origem). Se houver app mobile, reavaliar.

## Pagamento e assinatura (Fase 2)

Gateway ativo: **Asaas**, checkout hospedado (o app nunca vê número de cartão). O Mercado Pago
foi removido — a implementação que sobrou é `AsaasGateway` (`@Component @Primary`).

- `POST /api/assinatura/checkout` cria a sessão de checkout e devolve a **URL hospedada** no
  campo `url` (o Asaas manda em `link`; o gateway traduz). A assinatura nasce **PENDENTE**.
- Só o **webhook** muda o estado: `PAYMENT_CONFIRMED`/`PAYMENT_RECEIVED` → `ATIVA`;
  `PAYMENT_OVERDUE` → `EM_ATRASO` com carência; `SUBSCRIPTION_DELETED`/`PAYMENT_REFUNDED` →
  `CANCELADA` (o acesso continua até o fim do período pago).
- Idempotência por `(gateway, gateway_event_id)` único + consulta prévia.
- Webhook: `POST /api/webhooks/asaas`, autenticado pelo header `asaas-access-token`
  (comparação em tempo constante; sem token válido responde 401).
- Formas de pagamento no código: **Pix** (`billingTypes: PIX`, `chargeTypes: DETACHED`) e
  **cartão** (`RECURRENT` com `subscription`). Regras do Asaas que mordem: `RECURRENT` só aceita
  cartão, Pix exige chave Pix na conta e o `callback` do checkout precisa ser HTTPS público.

Endpoints: `GET /api/planos` (público) · `GET /api/assinatura` · `GET /api/assinatura/uso`
· `POST /api/assinatura/checkout` · `POST /api/assinatura/cancelar` · `POST /api/webhooks/asaas`.

Config: `ASAAS_API_KEY` (ou `backend/segredos/asaas.key`), `ASAAS_BASE_URL`,
`ASAAS_WEBHOOK_TOKEN`, `CONCURSO_APP_URL` (https, usado nos callbacks).

Smoke test: `python tools/teste-pagamento.py`.

**Diagnóstico de prontidão** (foi criado para o incidente de 30/11, quando a VM subiu com
`ASAAS_API_KEY` vazia e ninguém percebeu):

- `GET /api/publico/status` — público, sem segredo: informa `ok` (banco), `questoes`,
  `emailConfigurado`, `pagamentoConfigurado`, `ambientePagamento` (sandbox/producao),
  `chavePagamentoPresente`, `tokenWebhookPresente`, `loginGoogleConfigurado` e um campo
  `alerta` explicando a incoerência (ex.: chave de sandbox com base de produção).
- No boot, uma linha `DIAGNOSTICO banco=… email=… pagamento=… webhookToken=…` vai para o log.
- Testes: `StatusPublicoIntegrationTest` garante que responde sem login e **não vaza segredo**.

**Auditoria completa:** `docs/auditoria.md` (inventário, segurança por severidade, riscos e
prioridades P0/P1/P2).

## Limite do plano e tela de Planos

- `POST /api/questoes/{id}/responder` chama `AcessoService.exigirDireitoDeResponder`: conta FREE
  acima do limite diário recebe **429** com mensagem de upsell; PRO passa direto.
- O limite do FREE é contado a partir de `attempts` do dia (`America/Sao_Paulo`) — não existe
  contador paralelo para dessincronizar.
- A resposta do `responder` traz `restantesHoje` (null = ilimitado). O app mostra "Restam N questões
  hoje" a partir de 5 e, no 429, a mensagem do servidor com o botão "Ver planos"
  (`AvisoLimiteFree` em `App.tsx`; `LimiteFreeIntegrationTest`).
- **Checkout abandonado** (`CheckoutAbandonadoService`, V12 `assinaturas.lembrete_checkout_em`): de hora
  em hora, entre 9h e 20h de Brasília, quem tem assinatura `PENDENTE` (gateway real) criada entre 24 e
  72 h atrás, e-mail confirmado e nenhum plano pago recebe **um** e-mail com link `/?aba=planos`
  (o app abre na aba Planos). No máximo 1 por aluno a cada 30 dias. Desliga com
  `concurso.checkout.lembrete.habilitado=false`.
- Tela `frontend/src/Planos.tsx` (aba **Planos**): plano atual, medidor de uso do FREE, cards de
  PRO mensal/anual com economia, formulário de dados exigidos pelo checkout e redirecionamento
  para a página hospedada do Asaas. Se `pagamentoConfigurado` for false, o botão fica desabilitado.
- Smoke test do limite: `python tools/teste-limite-plano.py` (responde 10, espera 429 na 11ª e
  faz o checkout + webhook para confirmar a liberação do PRO).

## Área pública (sem conta)

O site abre para qualquer visitante: **landing**, **prática gratuita** e **planos**. Só o app
completo (questões, fixação, simulado, evolução, conta) exige login.

- **Prática gratuita**: o visitante escolhe **uma matéria** e responde **até 10 questões**.
  O teto é imposto no servidor (`PublicoController.LIMITE_QUESTOES`), não no frontend.
- `GET /api/publico/materias` — matérias com contagem de questões (público).
- `GET /api/publico/questoes?materia=X&quantidade=10` — sem gabarito e sem comentário;
  `quantidade > 10` responde **400**.
- `POST /api/publico/responder` — devolve `acertou`, `gabarito`, `explicacao` e `fundamento`.
- O interceptor libera `/api/publico/**`; **o resto de `/api/**` continua exigindo sessão**.
- Frontend: `SiteHeader.tsx` (nav + Entrar/Criar conta), `Inicio.tsx` (landing com hero,
  matérias, como funciona, diferenciais e planos) e `PraticaGratis.tsx` (fluxo das 10 questões).
  `Planos.tsx` aceita `anonimo` para a versão pública.
- Smoke test: `python tools/teste-pratica-gratis.py`.

## Fontes primárias de legislação (`docs/legislacao/`)

Textos oficiais baixados do portal **Legisla.Am** (Imprensa Oficial do AM) por
`tools/baixar-legislacao.py`. **É contra eles que questões de Legislação Institucional devem ser
conferidas** — antes de afirmar qualquer artigo, leia o dispositivo no arquivo.

| Arquivo | Norma |
|---|---|
| `lei-3514-2010.txt` | Lei 3.514/2010 — organização básica da PMAM (55 artigos) |
| `constituicao-estado-amazonas.txt` | Constituição do Estado do Amazonas (456 artigos) |
| `lei-4-044-2014.txt` | Lei 4.044/2014 — carreira e promoção de praças (32 artigos) |
| `lei-1-154-1975.txt` | Lei 1.154/75 — Estatuto dos Policiais Militares do AM (200 artigos) |

O Estatuto veio do **SAPL da ALE-AM** (`sapl.al.am.leg.br/norma/5603`, PDF), porque não está no
Legisla.Am. Pontos úteis já verificados: art. 13 (círculos hierárquicos), art. 27 (ética e deveres,
IX discrição / X sigilo), art. 58 § 2º (promoção é ato administrativo), art. 59 (antiguidade e
merecimento — **oficiais**; praças seguem a Lei 4.044/2014, art. 5º), art. 65 (licença especial,
red. Lei 2.199/1993: 3 meses por quinquênio).

## Critérios jurídicos (obrigatório — ver `docs/criterios-juridicos.md`)

**O alvo são cargos não privativos do Direito** (Soldado PM-AM, Investigador PC-AM): a FGV cobra
**a letra da lei e do edital**. O eixo do comentário é sempre o `fundamento` literal (artigo,
inciso, parágrafo, item do edital).

- `precedente` é **complemento opcional**, usado só quando: a questão invoca jurisprudência; o
  texto legal é omisso/ambíguo; ou houve alteração/divergência que muda a resposta hoje.
- Não transformar questão de lei seca em questão de jurisprudência — desalinha da banca.
- Hierarquia (CF → STF → STJ → TJ → lei → decreto → doutrina) serve para **conferir** se o
  dispositivo foi alterado ou superado, não para substituir a lei como fonte do comentário.
- `verificadoEm` = data da conferência contra a legislação vigente.
- **Proibido**: citar artigo/súmula/tema sem certeza; citar súmula cancelada ou superada; usar
  doutrina como lei.
- Questão cujo gabarito ficou obsoleto por mudança de lei não entra sem aviso explícito no
  comentário. Exemplo real já tratado: progressão de regime (art. 112 da LEP) — alterado pela
  Lei 14.843/2024 e reescrito pela **Lei 15.402/2026** (1/6 como regra, exceções de 20/25/30%,
  incisos IV a X vetados).

## Testes

```powershell
# backend (140 testes)
treino\tools\apache-maven-3.9.16\bin\mvn.cmd -s treino\tools\settings.xml -f concurso-am\backend\pom.xml test

# frontend (56 testes) — no sandbox do agente precisa de pool de threads
cd concurso-am\frontend
node node_modules\vitest\vitest.mjs run --pool=threads

# smoke test das contas (backend no ar em :8080)
python concurso-am\tools\teste-contas.py

# smoke test do pagamento (backend no ar com ASAAS_WEBHOOK_TOKEN e CONCURSO_APP_URL https)
python concurso-am\tools\teste-pagamento.py
```

- **Mockito** precisa de `-Djdk.attach.allowAttachSelf=true` (já no `maven-surefire-plugin`).
  Sem isso: `MockitoInitializationException`.
- **Vitest** com `npm test` falha no sandbox do agente (`Failed to start forks worker`) — usar
  `--pool=threads`. Fora do sandbox, `npm test` funciona.

## Armadilhas do ambiente

- **Nunca use `basic_auth` no Caddy deste projeto.** O app usa `Authorization: Bearer` no mesmo
  header; o navegador envia o `Basic` do Caddy e o token do app é sobrescrito — todas as APIs
  autenticadas passam a responder 401 (“Não foi possível falar com o servidor”). O login do app é
  a única proteção de acesso.
- **Healthcheck do container** deve bater em endpoint público (`/api/publico/materias`); usar rota
  autenticada deixa o container `unhealthy` e o Caddy não sobe (`depends_on: service_healthy`).
- **Flyway só no perfil prod** (`FLYWAY_ENABLED=true`, `DDL_AUTO=validate`). No perfil padrão
  (dev/testes com H2) ele fica desligado, senão a migration PostgreSQL quebra o contexto.
- No `.env`, valores com `$` (hash bcrypt do Caddy, que não usamos mais) precisam de aspas simples;
  o Compose interpola `$` caso contrário.


- **Matar o java à força deixa o H2 read-only** na próxima subida → apagar `backend/data/*` e
  reiniciar (o seed recria as 1.004). Confirmar que a pasta ficou vazia antes de subir.
- `mvn package` falha com "Unable to rename ...jar" se a aplicação estiver rodando → matar antes.
- `npm install` deve usar `--ignore-scripts` (sandbox bloqueia postinstall do esbuild).
- `tsc` só roda dentro de `frontend/` (o tsconfig está lá).
- PowerShell 5.1: `@(Invoke-RestMethod ...)` embrulha arrays; `curl --data-binary $var` corrompe
  JSON com aspas — para testar API use **Python** (`tools/teste-contas.py`) ou arquivo.
- Heredoc do PowerShell come backticks — não usar para escrever arquivos com Markdown/código.
- Acentuação embaralhada no console é só exibição; o arquivo e o banco são UTF-8.

## Estado em 2026-11-26 — onde parar e como retomar

| Fase | Situação |
|---|---|
| Banco de questões (1.004) | ✅ concluído |
| Contas: e-mail/senha, verificação, reset, LGPD, sessão | ✅ concluído |
| Login com Google (ID token + identidade externa) | ✅ concluído, incluindo reautenticação para excluir conta e trocar e-mail (falta testar com token real no navegador) |
| Postgres + Flyway | ✅ **validado localmente** (migration aplicada + Hibernate validate + seed); falta só o deploy |
| Deploy Oracle | ✅ **no ar** em https://qbconcurso.com.br (domínio próprio, HTTPS, Postgres + Flyway) |
| Fase 2: planos, assinatura, webhook Asaas | ✅ backend + tela de Planos + textos alinhados ao Asaas; falta validar o webhook no servidor (token/URL no painel) |
| Área pública (landing + prática grátis sem conta) | ✅ 1 matéria / 10 questões, teto imposto no servidor |
| Auditoria e diagnóstico | ✅ `docs/auditoria.md` + `/api/publico/status` + validação do `.env` no deploy (30/11) |
| Fase 3: limite FREE e cota de IA | 🔶 **limite FREE aplicado no responder (429)**; falta cota de IA por plano e rate limit por usuário |

**Para retomar:** `git log --oneline -8` mostra o ponto; rodar backend + frontend conforme acima;
`python tools/teste-contas.py` valida o básico em segundos.

**Pendências pequenas conhecidas:**
1. `RateLimiter` é global por processo — precisa ser por usuário antes de virar multiusuário.
2. Frontend: `localStorage` guarda o token (considerar cookie HttpOnly quando houver domínio próprio).
3. Testar o botão do Google no navegador com `http://localhost:5173` nas *Authorized JavaScript origins*.
4. ~~Conta só-Google não pode definir senha~~ — resolvido: `POST /api/usuario/senha`
   (`senhaAtual` ou `credential` do Google + `novaSenha`); troca encerra as outras sessões.

## Git

Repositório `rafaelb1451/concurso-am`, branch `main`. Não versionar `target/`, `node_modules/`,
`data/`, `dist/`, `*.log`, `.env`, `.env.local`. O push é feito manualmente pelo usuário — a rede do
git é bloqueada no sandbox do agente.

Commits recentes relevantes:

```
d4927f5 feat: login com Google via validacao de ID token
f638494 fix: semantica HTTP do login e teste de fumaca das contas
1ca5ffa feat: postgres em producao e preparacao do flyway
bed4787 feat: contas de usuario, sessoes, LGPD e evolucao do estudo
```
