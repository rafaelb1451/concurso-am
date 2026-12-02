# Planejamento de estudos (editais, cronograma, revisões e estatísticas)

Módulo que transforma o banco de questões em uma plataforma de estudo guiada: o aluno escolhe o
edital, informa a rotina e recebe um cronograma que cobre o conteúdo todo, com revisões espaçadas
e estatísticas de avanço, desempenho e constância.

## Visão geral

| Fase | O que entrega | Onde |
|---|---|---|
| 1. Editais | catálogo com filtros (área, UF, escolaridade, situação, busca) e edital verticalizado com progresso tópico a tópico | `EditalService`, `EditalTopicosSync`, `EditalSeeder`, `Editais.tsx` |
| 2. Cronograma | plano (minutos por dia, bloco, modo semanal ou ciclo, dificuldade por matéria), cronograma de N dias e painel "Hoje" | `PlanoEstudoService`, `MotorCronograma`, `Hoje.tsx`, `PlanoForm.tsx` |
| 3. Revisão e sessões | revisões de 24 h, 7 e 30 dias; cronômetro que registra horas líquidas por tipo (teoria, questões, revisão); lembrete diário por e-mail | `RevisaoEspacadaService`, `LembreteEstudoService` |
| 4. Estatísticas e formatos | avanço por matéria, acertos por tópico (pontos fortes e fracos), sequência de dias, meta semanal; PDFs e questões ligados a cada tópico | `EstatisticasEstudoService`, `EstatisticasPlano.tsx` |

## Modelo de dados (migration `V8__planejamento_estudos.sql`)

| Tabela | Papel |
|---|---|
| `editais` | um por certame: órgão, cargo, banca, área, escolaridade, UF, situação, datas, vagas, link |
| `edital_topicos` | árvore do edital (matéria → tópico, `pai_chave` para subtópico). `chave` estável = `slug(matéria)/slug(assunto)` |
| `progresso_topico` | status do aluno por tópico (`ESTUDANDO`, `ESTUDADO`); sem linha = não iniciado |
| `planos_estudo` | um plano ativo por aluno: minutos de segunda a domingo, bloco, modo, posição no ciclo, lembrete |
| `plano_materias` | dificuldade declarada (1 fácil, 2 média, 3 difícil) |
| `revisoes_agendadas` | revisão por tópico e etapa (1, 7, 30 dias), com `devida_em` e `feita_em` |
| `sessoes_estudo` (+3 colunas) | `tipo`, `edital_id`, `chave`: a sessão cronometrada vira estatística por tipo e tópico |

Progresso e revisões referenciam a **chave**, nunca o id do tópico: reconstruir a árvore não apaga
histórico. Tópico que sai do edital fica `ativo = false`.

## De onde vem o edital

- `backend/src/main/resources/editais.json`: dados do concurso (órgão, cargo, banca, área,
  escolaridade, UF). O seed **nunca inventa datas**: todo edital nasce `A_CONFIRMAR`.
- A árvore de tópicos é montada no boot (`EditalSeeder`, `@Order(6)`, depois das etiquetas de
  certame) a partir do conteúdo do certame no banco: matérias com ≥ 10 questões, ordenadas pelo
  volume (que espelha a cobrança da banca); assuntos com ≥ 3 questões viram tópico; os menores
  entram em "Demais assuntos de …". Peso da matéria: ≥ 20% das questões → 3, ≥ 8% → 2, resto 1.
- Situação, inscrições, prova, vagas, remuneração e link oficial são mantidos pelo admin
  (Admin → "Editais: situação e datas" ou `PUT /api/admin/editais/{certame}`). O boot não desfaz
  essa edição. "ABERTO" com prazo vencido aparece como encerrado; "PREVISTO" com início já
  alcançado aparece como aberto.

## Motor de cronograma (`MotorCronograma`)

Classe pura (sem Spring), testada isoladamente em `MotorCronogramaTest`. O cronograma não é
gravado: é recalculado a cada leitura a partir do plano, do progresso e das revisões pendentes.

1. Revisões vencidas entram primeiro, 15 min cada, limitadas a 40% do tempo do dia; o excedente
   passa para o dia seguinte.
2. O resto do dia vira blocos do tamanho escolhido (sobra < 25 min é absorvida pelo último bloco).
   Cada bloco é um tópico pendente: 60% teoria + 40% questões (~3 min por questão, 5 a 30).
3. A matéria do bloco vem de um `SeletorMateria`:
   - **semanal**: rodízio ponderado suave (peso da matéria × fator de dificuldade 0,75 / 1 / 1,5),
     sem repetir a matéria anterior enquanto outra estiver "em dia";
   - **ciclo**: sequência fixa (cada matéria ocupa 1 a 4 blocos por volta, intercaladas) que avança
     a cada bloco concluído, independentemente do dia da semana.
4. Cada tópico planejado gera, na simulação, revisões em +1, +7 e +30 dias: os próximos dias já
   mostram a carga de revisão que o estudo de hoje vai criar.
5. Com o edital todo estudado, os blocos viram "questões mistas de todo o edital".

No dia de hoje o serviço desconta o que já foi feito (teoria de tópicos marcados hoje, revisões
concluídas, sessões cronometradas — vale o maior) e mostra as tarefas concluídas no topo. A tarefa
de questões de um tópico estudado hoje se conclui sozinha quando o aluno responde a quantidade
pedida daquele assunto no banco.

A previsão de conclusão do edital simula até 120 dias.

## API

Públicas (sem dados do aluno): `GET /api/publico/editais?area=&uf=&escolaridade=&situacao=&busca=`
· `GET /api/publico/editais/{certame}`.

Com sessão (sempre sobre o usuário da sessão; nenhuma rota aceita id de usuário do cliente):

| Método e rota | Uso |
|---|---|
| `GET /api/editais/{certame}` | edital verticalizado com progresso, acertos e próxima revisão por tópico |
| `POST /api/editais/{certame}/progresso` `{chave, status}` | marca o tópico; `ESTUDADO` agenda as revisões |
| `GET/PUT/DELETE /api/plano-estudo` | plano (`GET` devolve `{plano: null}` sem plano) |
| `GET /api/plano-estudo/hoje` | painel do dia (404 sem plano) |
| `GET /api/plano-estudo/cronograma?dias=1..60` | cronograma + tópicos pendentes + previsão de conclusão |
| `POST /api/plano-estudo/topicos/concluir` `{chave}` | conclui o bloco (no ciclo, avança a posição) |
| `POST /api/revisoes/{id}/concluir` | conclui a revisão (404 se não for do aluno) |
| `POST /api/plano-estudo/sessoes` `{materia, duracaoSegundos, tipo, chave}` | sessão do cronômetro (até 6 h) |
| `GET /api/plano-estudo/estatisticas?certame=` | avanço, desempenho, constância |
| `PUT /api/admin/editais/{certame}` · `POST /api/admin/editais/{certame}/sincronizar` | admin |

## Segurança

- Controle de acesso pelo `AuthInterceptor` existente (sessão em cookie HttpOnly + cabeçalho
  `X-QB` contra CSRF, ou Bearer); rotas de admin exigem o papel `ADMIN`.
- Entradas validadas no servidor: chave de tópico só no formato `[a-z0-9-]+/[a-z0-9-]*` e precisa
  existir no edital; status, modo, minutos (0–720 por dia), bloco (25–120), dificuldade (1–3),
  matérias do plano precisam ser do edital; link oficial só `https://`; datas coerentes.
- Consultas por JPA/parâmetros nomeados (sem SQL concatenado); a busca do catálogo é feita em
  memória sobre texto normalizado.
- Rate limit por usuário nas escritas (`progresso`, `plano`, `sessao`, `admin-editais`).
- E-mail de lembrete com conteúdo escapado (`HtmlUtils`), opt-in no plano, idempotente por dia.
- LGPD: exportação (`GET /api/usuario/dados`) inclui plano, progresso e revisões; a exclusão da
  conta apaga plano, matérias do plano, progresso e revisões.

## Operação

- Lembretes: `concurso.lembretes.habilitado` (padrão `true`) e `concurso.lembretes.cron`
  (padrão `0 0 7 * * *`, fuso de Brasília). Só roda com SMTP configurado. Instância única: com
  mais de uma réplica, usar um lock distribuído (ex.: ShedLock) antes de escalar.
- CI (`.github/workflows/ci.yml`): testes do backend, boot no PostgreSQL 16 com Flyway +
  `ddl-auto=validate` (falha se alguma revisão for recusada) e tipos/testes/build do frontend.

## Limites conhecidos

- Não há fonte automática de editais abertos: a situação e as datas dependem do admin.
- A árvore de tópicos segue o banco de questões (o que a banca cobra), não o texto do edital
  publicado; tópico do edital sem questão no banco não aparece.
- Videoaulas e áudios não existem no acervo; o modelo liga a cada tópico os PDFs/mapas mentais e
  as questões. Um novo formato entra como mais um tipo de link no `TopicoView`.
- Notificação push não foi implementada (só e-mail).
