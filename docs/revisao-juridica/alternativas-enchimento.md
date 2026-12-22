# Alternativas com frase de enchimento (22/12/2026)

Distratores de questões autorais tinham sido alongados com frases genéricas ("conforme a disciplina legal aplicável à
hipótese descrita no enunciado da questão") que ajudavam a adivinhar a resposta. Foram corrigidas 2.018 questões
(3.209 alternativas). Letra e ordem do gabarito não mudaram; em 176 questões o texto da alternativa certa foi ajustado,
quase sempre só para tirar a mesma frase.

- **Fonte:** `backend/revisoes/rev-jur-zzz-enchimento-01.json`, mais `enunciados-manuais.json` (11) e `fundamentos.json` (8).
- **Como foi feito:** frases achadas por repetição do final das alternativas no banco; corte quando a correta continuava com
  tamanho parecido; reescrita com erro concreto nos demais casos; segunda leitura de todos os textos novos por outro revisor.
- **Defeitos encontrados no caminho:** texto de outra alternativa grudado (faixa e10703–e10798) e anotação de edição dentro
  da alternativa (e11911, e12823).

## Conteúdo corrigido, conferido na norma

| Questão | O que mudou |
|---|---|
| e13627 | Enunciado seguia a redação do art. 163, V, da CF anterior à EC 40/2003 |
| e23646 | Fundamento é o art. 521 da CLT, não o 514 |
| e19838 | Idade de 21 anos vale para as categorias D e E, não para a C (CTB, arts. 143 e 145) |
| e19857, e19827 | Dispositivo errado do CTB (o certo é o 230, II; e os 211 e 214, I) |
| e22044, e22048, e22073 | Enunciados ajustados aos arts. 189, 204 e 247 do CTB |
| e22494 | Estudo socioeconômico é competência (art. 4º, XI), não atribuição privativa, na Lei 8.662/1993 |
| e23323, e23748, e23756, e21185, e18161 | Precisão da alternativa certa (LRF, arts. 32, 37 e 43; CF, art. 164, § 3º) |
| e17472, e17473, e17475, e18619, e18620 | Citação da LDB |
| e18172 | Vedação está no art. 31, § 4º, e no art. 75, caput, da CF |
| e23868 | Distrator defensável (Decreto 3.691/2000 reserva dois assentos por veículo) |

## O que ficou em aberto

- Teses de STF, STJ, TST e TSE foram conferidas pela explicação da própria questão, não no inteiro teor.
- Medicina Legal, Criminologia, Sociologia e Geografia: conferência por conhecimento geral, sem fonte aberta.
- Em cerca de metade das questões corrigidas a alternativa certa é a mais longa, quase sempre por até 15%. No banco autoral todo
  isso acontece em cerca de 22% das questões, perto do acaso (20%).
- Muitas explicações terminam com frase genérica ("razão pela qual devem ser afastadas"); não foram alteradas.

## Segunda rodada: 326 questões da outra reescrita (22/12/2026)

A branch `claude/charming-noether-7990b7` alterou 326 questões que a primeira rodada não tocou. Todas foram lidas:

- 322 mudaram (nenhuma alternativa correta). Mais 11 com a mesma falha foram achadas na conferência: 333 questões, 373 alternativas. A maior parte só perdeu "em qualquer hipótese" e variantes.
- Cerca de 50 textos daquela versão foram reescritos aqui: frase truncada ou repetida, vírgula faltando ou correta longa demais.
- Oito alternativas ficaram como estavam, porque sem o "em qualquer caso" passariam a ser defensáveis
  (e13985 A e C, e18308 E, e19543 E, e24106 E, e26109 E, e27944 C, e28312 A).
- Fonte: `rev-jur-zzzz-enchimento-02.json`. O commit `8f18335` não deve ser juntado à `main`.
- A alternativa correta passou a ser a mais longa em cerca de 100 dessas 333 (eram 54), sempre dentro do limite de 25%.
- Estes textos não passaram por um segundo revisor.
