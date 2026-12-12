# Auditoria de segurança — QB Concurso (OWASP Top 10)

**Data:** 10/12/2026 · **Branch:** `main` (`4374d02`) · **Alvo:** https://qbconcurso.com.br (150.230.94.251) · **Repositório:** `rafaelb1451/concurso-am` (privado)

**Método:** leitura de código (backend, frontend, migrations, scripts de deploy/backup, Caddy/Docker),
revisão do GitHub (visibilidade, Dependabot, CI, proteção de branch) e testes **não destrutivos** contra a
produção (TLS, cabeçalhos, portas, endpoints sensíveis, comportamento anônimo). Nenhuma credencial foi
usada, nenhuma conta criada, nenhum dado alterado.

**Organização:** este relatório segue o **OWASP Top 10 (2021)**. Cada achado indica categoria,
severidade e evidência.

---

## Resumo executivo

A aplicação está **bem protegida nos fundamentos**: sessão em cookie `HttpOnly`+`SameSite`+`Secure` com
CSRF por cabeçalho próprio, senha PBKDF2, token de sessão/reset guardado como hash, OAuth Google validado
no servidor, webhook com token em comparação de tempo constante + idempotência, SQL todo parametrizado,
HTML de SEO com escape correto, CSP/HSTS/nosniff, container não-root e `read_only`, banco sem porta
publicada e TLS 1.3 (mínimo 1.2). Confirmei ao vivo a maior parte disso.

**Os riscos reais são três eixos:** (1) proteção de conteúdo (gabarito/comentário do banco pago é acessível
sem pagar); (2) design da conta de administrador ("primeiro cadastrado vira admin"); (3) endurecimento
operacional (não há limitação por IP no login, MFA, varredura de dependências Java, restrição de SSH, e há
um erro de exemplo no `.env.example` que reproduz a classe do incidente anterior do Asaas).

Nenhum caminho de **invasão remota crítica** (RCE/SQLi/SSRF/IDOR) foi encontrado.

---

## A01 — Broken Access Control (Controle de acesso quebrado)

### A01.1 · Gabarito e comentário do banco pago acessíveis **sem conta** — ALTO
`POST /api/publico/responder` (prática grátis) devolve `gabarito`, `explicacao` e `fundamento` de
**qualquer** `questaoId`, sem autenticação, sem limite diário de 10 questões e sem checar `ativa`.

- **Evidência (ao vivo):** `POST /api/publico/responder {"questaoId":19,"alternativa":0}` → `200` com
  `{"acertou":true,"gabarito":0,"explicacao":"O caput do art. 144 ...","fundamento":"CF/88, art. 144"}`.
- **Código:** `PublicoController.responder` (`questions.findById` sem filtro de `ativa`; só
  `limiter.exigir("publico-responder:"+ip, 20)`).
- **Impacto:** o banco inteiro (9.509 questões, com gabarito + comentário + fundamento — o produto pago)
  pode ser raspado anonimamente, inclusive questões tiradas do ar. A regra de produto "10 questões grátis"
  **não é imposta no servidor** para a prática anônima.
- **Correção:** impor limite diário por IP/visitante no servidor, não devolver `fundamento`/`explicacao` na
  amostra gratuita (ou devolver apenas o gabarito), e filtrar `ativa = true`.

### A01.2 · PDF com gabarito disponível para plano FREE — MÉDIO
`GET /api/materiais/{slug}/pdf` é autenticado, mas `MaterialService.entidade` só bloqueia quem tem escopo
pago e está fora do certame; **FREE (escopo vazio) passa**. O PDF traz até 5 questões + gabarito comentado
(`MaterialPdfService`). Um FREE contorna o limite de 10/dia baixando PDFs (10/min por usuário).
- **Correção:** exigir plano pago (ou aplicar o limite diário) também nos PDFs; avaliar se PDF deve ser
  recurso de assinante.

### A01.3 · "Primeiro usuário cadastrado vira admin" — ALTO (design)
`AuthService.cadastrar` (`usuario.setAdmin(usuarios.count() == 0)`) e `entrarComGoogle`
(`setAdmin(usuarios.count() == 0)`) promovem o primeiro registro a administrador. Não há como nomear,
revogar ou listar admins por configuração.
- **Impacto:** se a base for restaurada do zero, se o admin excluir a própria conta, ou numa corrida de
  cadastros simultâneos no primeiro boot, um usuário comum vira admin (importar questões, conceder/revogar
  assinaturas, ler todos os e-mails, trocar a chave da DeepSeek).
- **Correção:** substituir por bootstrap explícito (ex.: `ADMIN_EMAIL` na migração/seed, ou um comando de
  promoção), e tratar corrida do `count()==0` com unicidade.

### A01.4 (positivo) · Sem IDOR nos recursos do aluno
Endpoints de dados do usuário, planejamento, revisão e desempenho derivam `usuarioId` da sessão
(`@RequestAttribute ATTR_USUARIO_ID`), nunca de um id vindo do cliente. Revisão só revela gabarito de
questão que o próprio aluno já respondeu. Admin protegido por `exigirAdmin` em todos os endpoints.

---

## A02 — Cryptographic Failures (Falhas criptográficas)

| Item | Situação | Severidade |
|---|---|---|
| Senha (PBKDF2-HMAC-SHA256, 100k iterações, sal 16 B, compare em tempo constante) | Adequado, porém abaixo da recomendação atual (600k p/ SHA256; Argon2id preferível) | Baixo |
| Sessão: token 256 bits guardado como SHA-256; expira 30 dias | Adequado | — |
| Reset/verificação: token 256 bits, hash no banco, 2 h, uso único, revoga sessões no reset | Adequado | — |
| Cookie `qb_sessao`: `HttpOnly` + `SameSite=Lax` + `Secure` (`req.isSecure()` + `forward-headers`) | Adequado | — |
| `AuthView` ainda devolve o **token cru no JSON** de login/cadastro | Herança do localStorage; com cookie HttpOnly é redundante e expõe o token a qualquer XSS naquele instante | Baixo |
| Backups locais (`$HOME/backups/qb/*.dump`) **sem criptografia** | Só a cópia externa é GPG-AES256 (`backup-externo.sh`) | Médio |

---

## A03 — Injection (Injeção)

- **SQLi:** nenhuma. Todas as queries (JPQL e nativas) usam `:param`; nenhuma concatenação de string em SQL.
- **XSS:** escape correto em `HtmlPaginas.h()`/`texto()` e no JSON-LD (`\u003c`, `\u003e`, `\u0026`);
  frontend sem `dangerouslySetInnerHTML`/`innerHTML` em produção. CSP do app é fechada. Nas páginas com
  anúncio a CSP fica permissiva (`'unsafe-inline' 'unsafe-eval' https: http:`) — aceitável, pois anúncio é
  desligado por padrão e só para não logados.
- **Injeção de cabeçalho de e-mail:** assunto com caracteres de controle removidos (`SuporteController.limpar`)
  e Reply-To validado por regex. Sem achado.
- **Prompt injection (tutor):** sem impacto de segurança (o LLM não tem ferramentas nem acesso a rede);
  limita o uso a `max_tokens` 900 e há cota/plano. Risco residual é custo/qualidade.

---

## A04 — Insecure Design (Design inseguro)

- **A01.3** ("primeiro é admin") é também um problema de design.
- **Conta nasce verificada quando SMTP está desligado** (`AuthService.cadastrar`): se o SMTP cair em
  produção, qualquer pessoa cadastra um e-mail alheio já "verificado"; depois o dono real entra via Google e
  é vinculado à conta do atacante (account takeover via `entrarComGoogle` quando `emailVerificado==true`).
  — **MÉDIO/ALTO.** Correção: nunca marcar verificado sem envio real quando há domínio configurado; exigir
  confirmação por e-mail antes de qualquer vínculo por e-mail.
- **Webhook confia apenas no token** (`asaas-access-token`): forte (rand 24 B) e em tempo constante, e há
  checagem de valor/moeda (`valorConfere`). Se o token vazar, um atacante forja `PAYMENT_CONFIRMED` e ganha
  acesso pago. — **MÉDIO** (mitigável: rotacionar token, restringir IPs do Asaas quando possível).
- Funil anônimo por design, sem IP/e-mail (conforme a política de privacidade) — correto.

---

## A05 — Security Misconfiguration (Má configuração)

| Item | Situação | Severidade |
|---|---|---|
| Cabeçalhos (CSP, HSTS 1a, `nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy`, `Permissions-Policy`) | Presentes e corretos (verificado ao vivo); `Server` removido nas respostas do site | — |
| TLS | 1.3/1.2; 1.0/1.1 recusados; certificado Let's Encrypt válido | — |
| Portas | Só 22, 80, 443 abertas; 8080, 5432, 5433, 3000 etc. fechadas | — |
| SSH 22 | `Permission denied (publickey)` — só chave (bom); **sem restrição de IP de origem** na OCI | Baixo |
| `.env.example` com **ASAAS_API_KEY/ASAAS_BASE_URL/ASAAS_WEBHOOK_TOKEN duplicados** (segunda ocorrência aponta `https://api-sandbox.asaas.com/v3` e vence) | Reproduz a classe do incidente A1 anterior (chave zerada) na base de exemplo; quem copiar e preencher só o 1º bloco sobe produção contra sandbox | Médio |
| `docker-compose`/Dockerfile | não-root, `read_only`, `tmpfs /tmp`, `cap_drop ALL`, `no-new-privileges`, `mem_limit`, healthcheck em rota pública, `DDL_AUTO=validate`+`FLYWAY_ENABLED=true` | — |
| `GET /error` responde **500** | ruído (sem vazar stack); avaliar | Baixo |
| `OPTIONS` devolve `Allow: ... TRACE ...` | cosmético (TRACE retorna 405) | Baixo |
| `Server: Caddy` presente nas respostas de redirect (HTTP→HTTPS e www) | informação mínima | Baixo |

---

## A06 — Vulnerable and Outdated Components (Componentes vulneráveis/desatualizados)

- **nimbus-jose-jwt 9.37.4** = corrige CVE-2025-53864 (Dependabot marca "fixed"). OK.
- **openpdf 2.0.3** (geração de PDF) é antiga — avaliar upgrade/scan.
- **Sem varredura de dependências Java no CI**: o CI roda `npm audit` só no frontend. Dependabot cobre
  Maven/npm/docker/actions (semanal/mensal), mas não há `mvn org.owasp:dependency-check` nem CodeQL.
  **Code scanning está desligado** no repositório. — MÉDIO.
- Bases: temurin 21 (LTS), node 22, postgres 16-alpine, caddy 2 — razoáveis; Dependabot ignora major
  (decisão consciente).

---

## A07 — Identification and Authentication Failures (Falhas de identificação/autenticação)

- **Sem limite por IP no login** (só 10/min por IP, fraco p/ password spraying distribuído) e **sem MFA**.
  O bloqueio é por conta (5 tentativas/15 min). — MÉDIO (era P2 no audit anterior).
- Política de senha (≥10, maiúsc/minúsc/número), bloqueio por conta, reset que revoga sessões: adequados.
- OAuth Google: validação robusta (RS256 apenas, `iss`/`aud`/`exp`/`iat`/`email_verified`, JWKS com cache e
  rotação de `kid`, vínculo por `sub`). Adequado.
- Enumeração de conta no cadastro ("já existe") — Baixo.

---

## A08 — Software and Data Integrity Failures (Integridade de software e dados)

- Imagem publicada pelo CI (testado) e puxada por **SHA do commit**; deploy não compila na VM por padrão. OK.
- Actions fixadas por **tag** (`@v4`, `@v3`), não por SHA de commit — supply chain residual. Baixo.
- `npm ci` **sem `--ignore-scripts`** no job `imagem` (o padrão do projeto manda `--ignore-scripts`). Baixo.
- **Branch protection indisponível** (plano gratuito de repo privado): qualquer push em `main` publica imagem. Baixo/Médio.
- Repo **privado**; secret scanning/code scanning desligados (para repo privado exigem GitHub Advanced Security).
  Imagens sem assinatura (cosign). Baixo.

---

## A09 — Security Logging and Monitoring Failures (Falhas de log e monitoramento)

- **Vazamento de token em log:** `EmailService.enviar` com SMTP desligado faz
  `log.info("... Link: {}" , link)` — imprime o link de reset/verificação (token válido por 2 h) no log do
  app. Se o SMTP cair em produção, tokens caem no log. — MÉDIO. Correção: nunca logar o link.
- Auditoria existe (`AcessoAuditoria`, `eventos_pagamento` com gateway `manual` para concessões). OK.
- Monitoramento existe (`vigia.sh` + `saude-diaria.sh` + dead-man switch Healthchecks). **Confirmar na VM**
  que os crons estão realmente registrados (backup 03:10, externo 03:40, vigia */5, saúde 10:00) e que o
  restore foi testado.

---

## A10 — SSRF (Server-Side Request Forgery)

- **Sem superfície**: as únicas chamadas de saída usam URL fixa (Google JWKS, DeepSeek) ou de configuração
  (Asaas `base-url`, vinda de env — nunca do cliente). Nenhum endpoint aceita URL do usuário.

---

## Priorização (o que corrigir primeiro)

| # | Ação | Categoria | Severidade | Esforço |
|---|---|---|---|---|
| 1 | Impor limite real na prática grátis (A01.1): limite/dia por IP+visitante no servidor, não expor fundamento/comentário na amostra, filtrar `ativa` | A01 | ALTO | 2 h |
| 2 | Trocar "primeiro usuário é admin" por bootstrap explícito (`ADMIN_EMAIL`) | A01/A04 | ALTO | 1 h |
| 3 | Não nascer "verificado" quando SMTP cair; bloquear vínculo Google por e-mail não confirmado | A04 | ALTO | 2 h |
| 4 | Corrigir `.env.example` (remover bloco Asaas duplicado/sandbox) | A05 | MÉDIO | 10 min |
| 5 | Nunca logar link de reset/verificação (logar só o tipo de e-mail) | A09 | MÉDIO | 10 min |
| 6 | PDF com gabarito restrito a plano pago (A01.2) | A01 | MÉDIO | 1 h |
| 7 | Rate limit por IP no login + avaliar MFA | A07 | MÉDIO | 3–4 h |
| 8 | Criptografar backups locais (ou manter apenas no bucket cifrado) | A02 | MÉDIO | 1 h |
| 9 | CodeQL/dependency-check de Maven no CI; fixar Actions por SHA; `--ignore-scripts` | A06/A08 | MÉDIO | 3 h |
| 10 | Restringir IP de origem do SSH na OCI; validar crons e testar restore | A05/A09 | BAIXO | 1–2 h |
| 11 | Remover campo `token` do `AuthView` (cookie já cobre) | A02 | BAIXO | 30 min |

---

## O que está correto (não mexer sem motivo)

Sessão HttpOnly + CSRF por `X-QB`; hash de sessão/token no banco; validação do ID token do Google;
webhook autenticado + idempotente + `valorConfere`; SQL parametrizado; escape de HTML/JSON-LD; CSP/HSTS;
container endurecido e banco sem porta pública; TLS 1.2+; exclusão de conta/exportação LGPD; auditoria de
acesso e de concessões manuais; CI com testes e publicação de imagem por SHA.

---

## Correções aplicadas (10/12/2026)

| Achado | O que foi feito | Arquivos |
|---|---|---|
| A01.1 — gabarito anônimo sem limite | Prática grátis agora impõe **10 questões/dia por IP** (janela diária) e recusa questão inativa (`ativa=false`). O comentário/fundamento continua na amostra (é a regra de produto do FREE), mas o scraping passa a ser limitado. | `RateLimiter.java` (janela configurável), `PublicoController.java` |
| A01.2 — PDF com gabarito para FREE | `/api/materiais/{slug}/pdf` exige plano pago (403 para FREE). | `AcessoService.exigirPlanoPago`, `MaterialController.java` |
| A01.3/A04 — "primeiro usuário é admin" | Bootstrap por **`ADMIN_EMAIL`**; sem a variável, mantém "primeiro é admin" só como fallback de instalação nova. | `AuthService.java`, `application*.yml`, `docker-compose.yml`, `.env.example` |
| A04 — conta "verificada" sem SMTP | Em produção (`application-prod.yml`) a conta **nunca** nasce verificada sem envio real: sem SMTP o cadastro falha (503). Flag `CADASTRO_SEM_VERIFICACAO` só para dev/teste. | `AuthService.java`, `application.yml`, `application-prod.yml` |
| A05 — `.env.example` com Asaas duplicado/sandbox | Bloco duplicado removido; adicionadas `ADMIN_EMAIL` e `CADASTRO_SEM_VERIFICACAO` documentadas. | `.env.example` |
| A09 — token no log | Link de reset/verificação **não é mais logado** quando o SMTP está desligado. | `EmailService.java` |
| A06/A08 — CI | Actions fixadas por **SHA de commit**; `npm ci --ignore-scripts` no build da imagem. | `.github/workflows/ci.yml` |
| A07 — força bruta distribuída | Além do limite por minuto, teto **por hora** por IP (login 60, cadastro 20, reset 15) e **por e-mail alvo** no login (30/h, qualquer IP). MFA continua pendente. | `AuthController.java` |
| A05 — `/error` e `OPTIONS` | `GET /error` direto devolve 404 JSON limpo (antes 500); Caddy remove `Allow` (que listava TRACE) e `Server` também no redirect do `www`. | `ErroController.java`, `Caddyfile` |
| Testes | Ajustados/novos testes para os novos comportamentos (admin por e-mail, cadastro sem verificação, PDF só para pago). Suíte completa: **223 testes verdes**. | `AuthServiceTest`, `ContaSemSenhaTest`, `MaterialPdfTest` |

**Revisado e não alterado:** remover `token` do `AuthView` (A02) exige mexer em `Auth.tsx`, que hoje usa `auth.token` para saber se a conta entrou (vs. precisa confirmar e-mail) — fica para uma mudança conjunta com o frontend. Enumeração no cadastro ("já existe") mantida por usabilidade. Limites de payload (form 200 KB) e mensagens de erro sem detalhe técnico já estão corretos.

**Permanecem como ação operacional (fora do repositório):** restringir IP de origem do SSH na OCI,
confirmar os crons na VM (backup/vigia/saúde), avaliar MFA e habilitar varredura de dependências Java
(Dependabot já cobre Maven; CodeQL/dependency-check exigem GitHub Advanced Security no repo privado).
