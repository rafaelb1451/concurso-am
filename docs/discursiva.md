# Treino de discursiva

Aba **Discursiva** do app (`/api/discursiva/**`): redação, questão discursiva e situação-problema por certame,
com espelho de correção e autoavaliação.

## Certames e formato de referência
O formato de cada um veio do guia de estudo do certame em `materiais.json`, não de nova leitura dos editais.
Confirme no edital antes de divulgar.

| Certame | Temas | Formato usado |
|---|---|---|
| ANPD | 9 | Edital 1/2026 (Cebraspe): redação e situação-problema, 20 pts e até 20 linhas cada |
| PM-AM | 2 | Edital 01/2021 (FGV), Soldado: questão de até 15 linhas e redação de até 30 (5 pts cada; aqui escala 10) |
| PC-AM | 1 | Edital 02/2021 (FGV): questão de até 15 linhas, 10 pts |
| IPAM-PORTO-VELHO | 1 | Edital 001/2026 (IBADE): questões de 50 pts; as 30 linhas são escolha de treino |
| PF, PRF | 1 + 1 | Editais 1/2025 e 1/2021 (Cebraspe): até 30 linhas, 20 pts |
| POLITEC-RO | 2 | Edital 1/2022 (Cebraspe): caso de Perito (30 linhas, 25 pts) e redação de Agente (escala de treino) |
| PC-AC | 1 | Edital 001/2017 (IBADE): 20 pts; extensão de treino |
| PM-AC | 1 | Prova de Oficial 2023 (Idecan): 20 a 30 linhas |
| PC-PA | 1 | Edital de 2020 (AOCP): 15 a 30 linhas, 10 pts |
| SEDUC-TO | 1 | Edital 001/2023 (FGV): 20 a 30 linhas, 30 pts |
| SEDUC-AM | 1 | Edital 01/2018 (Instituto Acesso): 20 a 30 linhas, escala 100 |
| SEDUC-PA | 1 | Edital 001/2026 (FGV): 15 a 30 linhas, 10 pts |
| SEFAZ-AC | 1 | Seleção 2023/2024 (Cebraspe): extensão e escala de treino |
| SESACRE, SESPA-PA | 1 + 1 | IBFC 2022 e Consulplan 2023: 20 a 30 linhas |
| CREA-AM | 2 | Só o contrato com o Instituto Access; **edital não saiu** |

**Sem temas, de propósito** (o guia diz que não havia discursiva ou não menciona): DPE-AM, DPE-AM-TI, TJ-AM, TJ-AP,
TRF4-TI, MANAUSPREV, SEFAZ-PA, SUSAM-AM, SESAU-RO, SAUDE-AP, ALEPA, PC-TO, PM-RR e PM-RR-SOLDADO. **ITERPA**: só um
termo de referência de 2023 fala em discursiva. Quando sair edital, acrescentar os temas.

## Fluxo do aluno
Escolhe o certame → abre o tema (enunciado, sem espelho) → escreve com contador de linhas/palavras/caracteres e
cronômetro opcional → salva rascunho → envia → vê o **espelho** (critérios e pesos, resposta-modelo, erros comuns,
fundamento) → autoavalia nota por critério (inteiros de 0 ao peso) → acompanha a evolução. No Plus, pode pedir
correção assistida por IA.

## Dados (migrations `V23__treino_discursiva.sql` e `V24__discursiva_linhas_minimas.sql`)
- `discursiva_temas` (conteúdo autoral; `codigo` único; `tipo` REDACAO|QUESTAO|SITUACAO_PROBLEMA; `linhas_minimas` opcional; `formacao` DIREITO, TI,
  DADOS_REGULACAO ou QUALQUER nas situações), `discursiva_criterios` (peso por critério; a soma tem de fechar a
  `pontuacao_maxima`).
- `discursiva_respostas` (texto do aluno, linhas/palavras/caracteres, `status` RASCUNHO|ENVIADA|APAGADA, tempo,
  nota total, correção de IA) e `discursiva_notas` (nota por critério). `usuario_id` sem FK, como as demais
  tabelas do aluno.
- Seed: `backend/src/main/resources/seed-discursiva.json` (`DiscursivaSeeder`, idempotente pelo `codigo`;
  critérios casados pela posição, então mudar texto/peso preserva as autoavaliações; tema inválido é ignorado com
  WARN; tema que sai do arquivo não é apagado, use `"ativo": false`). O arquivo é **gerado** por
  `python3 tools/gerar-seed-discursiva.py`, que confere a soma dos pesos e se a resposta-modelo cabe na faixa de
  linhas; edite o script, não o JSON.
- Pontos: a escala oficial quando é 10 ou mais; quando a prova valia menos (PM-AM), escala de 10. Só inteiros.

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
  pedagógico: passar dele ou ficar abaixo do mínimo só gera aviso, não bloqueio).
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
- Nota oficial: o espelho é **autoral**, não o padrão oficial da banca.
- Notas fracionárias (Cebraspe usa décimos em alguns quesitos): aqui só inteiros.
- **Revisão jurídica antes de divulgar.** Só a questão de promoção da PM-AM (Lei 4.044/2014) e os temas da ANPD
  foram conferidos em `docs/legislacao`. Penal, processo penal, tributário, previdência, criminalística, Confea e
  pedagogia foram escritos por conceito, sem citar artigo e sem fonte compilada.
- Revisar o texto jurídico dos temas com o responsável jurídico antes de divulgar; o art. 37 da CF não está em
  `docs/legislacao` (citado de memória, texto estável). A designação da ANPD como autoridade do ECA Digital
  não foi afirmada nos textos por não constar nas normas compiladas (o texto fala em "autoridade administrativa
  autônoma", art. 34).
- Corrida teórica no limite FREE (duas requisições simultâneas podem passar em 3 envios).

## Validação
V23 e V24 (`linhas_minimas`) conferidas em PostgreSQL 16 (perfil prod, `FLYWAY_ENABLED=true`, `DDL_AUTO=validate`, banco vazio): 23 migrations
aplicadas, boot com validação do Hibernate e os 28 temas carregados. A correção por IA só foi testada com o provedor
simulado. A suíte do frontend, com a máquina carregada, precisou de `--testTimeout=30000`.

## Testar
`cd backend && JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 mvn -q test -Dtest='Discursiva*'` e
`cd frontend && npx vitest run --pool=threads src/Discursiva.test.tsx src/discursiva.test.ts`.
