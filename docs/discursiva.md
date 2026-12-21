# Treino de discursiva

Aba **Discursiva** do app (`/api/discursiva/**`): redação e situação-problema por certame, com espelho de
correção e autoavaliação. Primeiro certame: **ANPD** (Cebraspe, Edital nº 1/2026: redação de 20 pts e questão
discursiva de 20 pts, até 20 linhas cada).

## Fluxo do aluno
Escolhe o certame → abre o tema (enunciado, sem espelho) → escreve com contador de linhas/palavras/caracteres e
cronômetro opcional → salva rascunho → envia → vê o **espelho** (critérios e pesos, resposta-modelo, erros comuns,
fundamento) → autoavalia nota por critério (inteiros de 0 ao peso) → acompanha a evolução. No Plus, pode pedir
correção assistida por IA.

## Dados (migration `V23__treino_discursiva.sql`)
- `discursiva_temas` (conteúdo autoral; `codigo` único; `tipo` REDACAO|SITUACAO_PROBLEMA; `formacao` DIREITO, TI,
  DADOS_REGULACAO ou QUALQUER nas situações), `discursiva_criterios` (peso por critério; a soma tem de fechar a
  `pontuacao_maxima`).
- `discursiva_respostas` (texto do aluno, linhas/palavras/caracteres, `status` RASCUNHO|ENVIADA|APAGADA, tempo,
  nota total, correção de IA) e `discursiva_notas` (nota por critério). `usuario_id` sem FK, como as demais
  tabelas do aluno.
- Seed: `backend/src/main/resources/seed-discursiva.json` (`DiscursivaSeeder`, idempotente pelo `codigo`;
  critérios casados pela posição, então mudar texto/peso preserva as autoavaliações; tema inválido é ignorado com
  WARN; tema que sai do arquivo não é apagado, use `"ativo": false`). 9 temas da ANPD: 5 redações (dados e
  administração pública, regulação, transformação digital, crianças no ambiente digital, ética pública) e 4
  situações-problema (Direito, TI, Dados e Regulação, Qualquer formação).

## Regras no servidor
- **Sem sessão = 401.** Mutação pelo cookie exige `X-QB` (padrão do app). Não há rota pública: o espelho nunca vai
  para página de SEO.
- **FREE**: 2 envios por semana (segunda a domingo, fuso de São Paulo; `concurso.discursiva.free-por-semana`).
  Rascunho não conta. Passou: 429 com mensagem. Apagar um envio **não devolve** a cota: vira "lápide"
  (`APAGADA`, texto/notas/correção apagados, resta só a data do envio).
- **BASICO/PLUS**: sem limite de envios, mas só nos certames contratados (`AcessoService.exigirEscopo`, 403 e
  auditoria fora do plano). FREE não tem escopo (amostra), como no resto do app.
- Leitura/alteração de resposta sempre filtra pelo dono; id de outro aluno responde **404**.
- Espelho só depois do envio. Texto até 6000 caracteres (limite de segurança; o limite de linhas do tema é
  pedagógico: passar dele só gera aviso, não bloqueio).
- Mínimo de 20 caracteres para enviar. Cronômetro vem do navegador e é cortado em 6 h.
- Linha estimada: cada parágrafo = `ceil(caracteres / 90)`; parágrafo vazio não conta. Frontend
  (`discursiva.ts`) e backend (`DiscursivaTexto`) usam a mesma conta; vale a do servidor.

## Correção por IA (decisão)
Reaproveita o `DeepSeekService` do tutor (novo método `completar`), só no plano com Tutor (PLUS), na **mesma cota
diária do Tutor** (`exigirTutor`/`registrarUsoTutor`; o uso só é contado se houver resposta) e com limite de 4 por
minuto. Regras iguais às do tutor: erro do provedor vai só para o log (cliente recebe 502 genérico), chave nunca
exposta. Diferenças deliberadas: **não passa pelo cache do tutor** (o cache é global e o texto do aluno é dado
pessoal) e o texto só é enviado quando o aluno clica, com aviso na tela. O texto do aluno vai entre marcadores e o
prompt manda ignorar instruções dentro dele; o espelho vai só no prompt de sistema. A IA sugere notas, mas **não
preenche** a autoavaliação.

## Privacidade / LGPD
`privacidade.html` (v. 21/12/2026), Central de Ajuda, `/faq`, exportação de dados (`DadosPessoaisService`) e
exclusão de conta (`ExclusaoContaService` apaga notas e respostas) atualizados. O funil anônimo não recebe nada
da discursiva.

## O que ficou de fora
- Painel admin para cadastrar/editar temas (hoje só pelo JSON do seed).
- Nota oficial: o espelho é **autoral**, no estilo Cebraspe, não o padrão oficial da banca.
- Notas fracionárias (Cebraspe usa décimos em alguns quesitos): aqui só inteiros.
- Revisar o texto jurídico dos temas com o responsável jurídico antes de divulgar; o art. 37 da CF não está em
  `docs/legislacao` (citado de memória, texto estável). A designação da ANPD como autoridade do ECA Digital
  não foi afirmada nos textos por não constar nas normas compiladas (o texto fala em "autoridade administrativa
  autônoma", art. 34).
- Corrida teórica no limite FREE (duas requisições simultâneas podem passar em 3 envios).

## Validação
V23 conferida em PostgreSQL 16 (perfil prod, `FLYWAY_ENABLED=true`, `DDL_AUTO=validate`, banco vazio): 23 migrations
aplicadas, boot com validação do Hibernate e os 9 temas carregados. A correção por IA só foi testada com o provedor
simulado. A suíte do frontend, com a máquina carregada, precisou de `--testTimeout=30000`.

## Testar
`cd backend && JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 mvn -q test -Dtest='Discursiva*'` e
`cd frontend && npx vitest run --pool=threads src/Discursiva.test.tsx src/discursiva.test.ts`.
