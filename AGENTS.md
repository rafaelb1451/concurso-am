# QB Concurso — Quebrando a Banca

Plataforma de questões para concursos (foco: **Soldado PM-AM** e **Investigador PC-AM**, banca **FGV**).
QB = "Quebrando a Banca", não "question bank". No ar em https://qbconcurso.com.br.

**Este arquivo tem só o que vale sempre.** Antes de mexer num assunto, leia a seção dele em
`docs/referencia-projeto.md` (`grep -n "^## " docs/referencia-projeto.md`) ou o doc indicado em "Onde está o resto".

## Stack

Java 21 + Spring Boot 4.0.9 · React 19 + TypeScript + Vite 8 + Tailwind v4 · H2 em arquivo no dev,
PostgreSQL 16 + Flyway em produção · Docker Compose + Caddy na Oracle Cloud. O Spring serve o SPA e a API.

- `backend/src/main/java/com/concurso`: `domain`, `repo`, `service` (e `service/planejamento`), `web`, `seed`,
  `seo` (páginas públicas em HTML, sitemap, AdSense), `integration/payment` (PagBank).
- `frontend/src`: telas em `.tsx`, chamadas em `api.ts`, tipos e testes ao lado. Páginas legais em `frontend/public`.
- `tools/`: scripts de conteúdo. `scripts/`: operação da VM. `backend/revisoes`, `backend/lotes`: fontes dos seeds.

## Rodar e testar (Linux)

O JDK padrão da máquina é o 26; aponte para o 21. Não há `mvnw` nem script de lint.

```bash
cd backend && JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 mvn spring-boot:run   # :8080
cd frontend && npm run dev                                                       # :5173, proxy para :8080
cd backend && JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 mvn -q test
cd frontend && npx tsc -b && npx vitest run --pool=threads && npx vite build
```

- `npm install` sempre com `--ignore-scripts`. `tsc` só dentro de `frontend/`.
- Matar o Java à força deixa o H2 só leitura: apagar `backend/data/*` e subir de novo.
- Comandos do Windows e smoke tests (`tools/teste-*.py`): na referência.

## Decisões de produto (não mudar sem combinar)

- Banca alvo é FGV. Procedência sempre visível (`PROVA` ou `AUTORAL`).
- Questão de prova vem de caderno oficial, com banca, ano e órgão. Autoral exige `fundamento`, 5 alternativas e
  distratores plausíveis.
- Planos: FREE (10 questões/dia), BASICO R$ 29,90 (1 certame), PLUS R$ 59,90 (3 certames + tutor de IA).
- Pagamento só pelo **PagBank**, checkout hospedado. Só o webhook muda o estado da assinatura.
- Gabarito e comentário não aparecem nas páginas públicas de SEO.
- No site, cada disciplina tem uma página só (`materiais-unificados.json`); material novo por certame entra em `reune`.
- Meta de conteúdo: 1.000 questões por matéria geral; as de um estado ou município ficam de fora.

## Regras jurídicas do conteúdo

O eixo do comentário é a **letra da lei** (artigo, inciso, parágrafo). Jurisprudência é complemento. **Proibido** citar
artigo, súmula ou tema sem certeza, usar súmula superada ou doutrina como lei. Legislação do Amazonas se confere em
`docs/legislacao/`. Detalhes: `docs/criterios-juridicos.md`.

## Banco de questões: o que quebra se esquecer

- Os seeds **só inserem**. A produção só recebe questão nova pelo `seed-extra.json` (importa por hash do enunciado).
- `seed-extra.json` **nunca é reordenado**: as revisões apontam para o índice. Anexar com
  `node tools/extrair/anexar-lote.mjs lote.json`.
- Questão sem `assunto`, com alternativa vazia ou dificuldade fora de 1–3 é recusada (só um `WARN` no log).
- Corrigir questão existente: `backend/revisoes/rev-NN.json` + `node tools/revisoes.mjs montar`. Nunca muda o gabarito
  nem a ordem das alternativas.
- Tirar do ar: `backend/revisoes/desativar.json` (coluna `ativa`), nunca apagar. O que o admin decide pelo painel
  (`circulacao_manual`) vale acima das revisões.
- `seed-revisoes.json` e `seed-certames.json` são gerados: não editar à mão. Lote novo pede
  `node tools/mapear-certames.mjs` e `node tools/relatorio-dificuldade.mjs lote.json` (reprova acima de 25%).
- Mudar nome de matéria ou assunto usado em edital exige migration (ver `V14`): o progresso do aluno usa
  `slug(matéria)/slug(assunto)`.
- Limites de coluna: `cargo` e `orgao` 80, `banca` 40. Valor maior derruba o boot.
- O passo a passo para extrair caderno está em "Modelo e regras", na referência.

## Backend e segurança

- Mudança de schema = migration nova em `db/migration` (Flyway só no perfil prod, com `validate`).
- `/api/**` exige sessão, exceto `/api/publico/**`, login/cadastro/recuperação e o webhook do PagBank.
- Sessão em cookie HttpOnly `qb_sessao`; mutação pelo cookie exige o cabeçalho `X-QB`. Bearer ainda é aceito.
- Conta Google se liga por `(provider, sub)`, **nunca por e-mail**. Excluir conta e trocar e-mail pedem senha ou ID token novo.
- Limites (FREE diário, prática grátis) são impostos no servidor. Erro de provedor externo vai para o log, nunca ao cliente.
- **Nunca** usar `basic_auth` no Caddy: sobrescreve o `Authorization` do app.
- Healthcheck do container sempre em rota pública.
- O funil é anônimo de propósito (sem IP, e-mail ou ligação com a conta): a política de privacidade promete isso.
- **AdSense** (`seo/Anuncios.java`): desligado por padrão, só em páginas públicas de conteúdo, nunca para quem está
  logado, e só carrega após consentimento. Mudou coleta ou terceiro, mudar `privacidade.html`. Ver `AUDITORIA_ADSENSE.md`.

## Interface

- Paleta: neutro quente `ink-*`, azul-marinho `brand-*`, dourado `accent-*`. Verde e vermelho (`ok-*`, `err-*`) **só para
  feedback**. Fonte Inter. Classes prontas em `index.css`: `qb-card`, `qb-btn`, `qb-btn-ghost`, `qb-chip`, `qb-label`.
- Sem service worker, de propósito (nada de versão velha em cache).
- Mudou regra de produto (limite, plano, aba): atualizar `PERGUNTAS` em `CentralAjuda.tsx` e o `/faq` em `SeoController`.

## Git e deploy

- Repositório `rafaelb1451/concurso-am`, branch `main`. **O push é feito pelo usuário.**
- Não versionar `.env`, `.env.local`, `data/`, `target/`, `dist/`, `node_modules/` nem PDFs baixados.
- O CI publica a imagem ARM e o `scripts/deploy.sh` a baixa. O deploy não recarrega o Caddy: se o `Caddyfile` mudou,
  `docker compose up -d --force-recreate caddy` na VM.
- **Nunca** `docker image prune -a` na VM: apaga a imagem de rollback.

## Onde está o resto

| Assunto | Arquivo |
|---|---|
| Detalhes de tudo: variáveis de ambiente, API, extração de provas, funil, revisão, ajuda, pagamento | `docs/referencia-projeto.md` |
| Operação da VM, alertas, backup, deploy | `docs/runbook.md`, `DEPLOY.md` |
| Editais, cronograma e revisão espaçada | `docs/planejamento-estudos.md` |
| Acesso por plano e certame | `docs/access-control.md` |
| PagBank | `docs/integracao-pagbank.md` |
| Treino de discursiva | `docs/discursiva.md` |
| LGPD · SEO · AdSense | `docs/lgpd.md` · `docs/seo.md` · `AUDITORIA_ADSENSE.md` |
| Escrever lote autoral | `docs/guia-lote-autoral.md` |
| Segurança e riscos | `docs/auditoria.md` |
