# Revisão jurídica — grupo "Direito público" (seed-extra, índice ≥ 13399)

Escopo: questões **ativas** e **novas** (id `e<índice>` com índice ≥ 13399, fora de `desativar.json`) das matérias abaixo.
Total no escopo: **4.360** questões. Não existem questões novas de Direito Tributário, Constitucional e Administrativo
no `seed-extra.json` (índice ≥ 13399); as de Atualidades também foram todas lidas.

Arquivos entregues: `backend/revisoes/rev-jur-publico-01.json` (40 questões revisadas),
`backend/revisoes/desativar-jur-publico.json` (90 ids, para o coordenador unir ao `desativar.json`),
`backend/revisoes/rev-jur-publico-02.json` (69 revisões da segunda rodada) e este relatório.
`seed-revisoes.json` foi regenerado por `node tools/revisoes.mjs montar` (0 erros). Gabarito e ordem das alternativas
nunca foram alterados.

## 1. Cobertura por matéria

| Matéria | Ativas novas | Lidas | Não lidas |
|---|---|---|---|
| Direito Previdenciário | 279 | 279 (todas) | 0 |
| Direito Eleitoral | 120 | 120 (todas) | 0 |
| Legislação Institucional (PM-AM) | 146 | 146 (todas) | 0 |
| Direito Financeiro | 575 | 575 | 0 |
| Administração Financeira e Orçamentária | 565 | 565 | 0 |
| Direito Assistencial | 506 | 506 | 0 |
| Legislação Educacional | 458 | 458 | 0 |
| Legislação do SUS | 518 | 518 | 0 |
| Ética Profissional | 497 | 497 | 0 |
| Controle Interno e Auditoria | 239 | 239 | 0 |
| Atualidades | 457 | 457 | 0 |
| **Total** | **4.360** | **4.360** | **0** |

Esta tabela e as seções 1 a 6 são o retrato da **primeira rodada**, em que as alternativas foram lidas cortadas em todas
as matérias (inclusive Previdenciário, Eleitoral e Institucional). A leitura com o texto inteiro está na seção 7.

## 2. O que foi conferido contra fonte

Fonte oficial consultada (Planalto, texto compilado, em dezembro de 2026):

- Constituição Federal: art. 35, 100, 158, 159, 163, 166 (§§ 9º, 11, 12, 16), 166-A, ADCT art. 42 e 87.
- Lei 9.504/1997: art. 8º, 9º, 10, 11 (§ 1º e § 2º, este alterado pela Lei 15.230/2025), 36 e 47, § 2º.
- Lei 7.827/1989, art. 6º; Lei 10.259/2001, art. 17, § 1º; Lei 14.113/2020, art. 25; Lei 6.360/1976, art. 12.
- Lei 8.213/1991: art. 24 (parágrafo único) e art. 27-A.
- Lei Complementar 187/2021: art. 36 e 37 (validade da certificação).
- Lei 9.394/1996 (LDB): art. 12, VIII (Lei 15.231/2025), art. 24, I (Lei 14.945/2024), art. 26, § 5º, art. 35-D.
- Lei 14.237/2021: texto vigente (Auxílio Gás do Povo, MP 1.313/2025 e Lei 15.348/2026).
- Legislação Institucional (PM-AM): conferida **somente** contra `docs/legislacao/` (Lei 3.514/2010, Lei 1.154/1975,
  Lei 4.044/2014 e Constituição do Estado do Amazonas, art. 113). Todas corretas.

O restante (Lei 8.212/8.213 fora dos artigos acima, Lei 9.717, LC 109, EC 103, LRF, Lei 4.320, Resoluções do Senado
40 e 43/2001, Portaria 163/2001, LOAS, Lei 14.601, LC 141, Decreto 7.508, Lei 8.112, Lei 12.813, Lei 12.527, Lei 13.460,
Lei 12.846 etc.) foi conferido **de memória/conhecimento** e a ausência de erro nesses itens não é verificação em
fonte primária. Isso vale também para a SV 13 (os Temas 6, 500 e 793 foram conferidos depois, abaixo).

**Conferido depois:** texto das teses dos Temas 6, 500 e 793 no portal do STF (compatíveis com e20921, e20922 e
e19781); CF art. 37, XVI, com a EC 138/2025; Decreto 1.171/1994 (incisos da Comissão de Ética) e Decreto 6.029/2007,
arts. 5º e 13. Portaria 163: a modalidade 71 (consórcios, Portaria 688/2005) apareceu na busca; as modalidades 70 e 72
**não** foram confirmadas na fonte, então a e22243 segue na lista de desativação.

Também no Planalto, nas últimas leituras: LRF, arts. 36, 44, 51, 56 e 72; CF, art. 20, § 1º (EC 102/2019); Lei
11.738, art. 5º (Lei 15.437/2026); Lei 11.947, art. 14, e Lei 15.226/2025; Lei 10.671 (revogada pela Lei 14.597/2023).
O acórdão da ADI 2324 (art. 56, caput, da LRF) foi conferido no portal de legislação do Senado.

**Pedido e não feito:** releitura, lei por lei, de todas as questões que citam Lei 8.212/8.213 (além dos arts. 24 e 27-A),
EC 103, LRF, Lei 4.320, LOAS, LC 141, Decreto 7.508, Leis 8.112, 12.813, 12.527 e 12.846; e o texto da SV 13 no STF.

## 3. Correções (40 questões, em `rev-jur-publico-01.json`)

| id | Problema | Fonte |
|---|---|---|
| e26716 | Explicação omitia que a Lei 15.230/2025 mudou o art. 11, § 2º (vereador: data-limite do registro; demais Casas: posse presumida). Gabarito segue válido. | Lei 9.504, art. 11 § 2º |
| e26788 | Alternativa dizia "desempenho nas eleições"; o critério legal é a representação na Câmara (90%) e a igualdade (10%). | Lei 9.504, art. 47 § 2º |
| e13639 | Citava CF art. 167, VIII; fundos são o inciso **IX** (VIII é déficit de empresas). | CF art. 167 |
| e17048 | ICMS aos municípios: 3/4 e 1/4 superado. Hoje 65% valor adicionado e até 35% por lei estadual (mín. 10 p.p. por indicadores de aprendizagem). | CF art. 158 (EC 108/2020) |
| e17055 | Explicação citava art. 35, III; dívida fundada é o inciso **I**. Alternativa E também podia ser tida como correta (art. 35, III cobre ensino e saúde); reescrita. | CF art. 35 |
| e17045 | Explicação sem a base completa: art. 166 § 16 (pessoal) combinado com art. 166-A § 1º (pessoal e endividamento). | CF art. 166, 166-A |
| e19299 | FPM 24,5% desatualizado. Hoje FPE 21,5% e FPM 22,5% + 1% (dez.) + 1% (jul.) + 1% (set., EC 112/2021). | CF art. 159, I |
| e19312, e20440 | "60 salários mínimos para a Fazenda federal" atribuído ao ADCT art. 87, que só trata de 40 (Estados/DF) e 30 (Municípios). O 60 vem da Lei 10.259/2001, art. 17 § 1º. | ADCT art. 87; Lei 10.259 |
| e22613 | "Dívida pública mobiliária federal" não é a redação do art. 163 (dívida pública externa e interna). | CF art. 163 |
| e23726 | Limite das emendas individuais (§ 11) é 2% da RCL após a EC 126/2022, não 1,2%. | CF art. 166 §§ 9º, 11 |
| e14603 | Os 1,8% do Nordeste vêm da Lei 7.827/1989, art. 2º, não do texto constitucional. | Lei 7.827/1989 |
| e21949 | Sobra do FUNDEB pode ser usada no primeiro **quadrimestre** seguinte, não trimestre. | Lei 14.113/2020, art. 25, § 3º |
| e22002 | Registro sanitário: prazo definido pela Anvisa, até 10 anos, não 5 fixos. | Lei 6.360, art. 12, § 1º (Lei 13.097/2015) |
| e18589 | Faltas a notificar ao Conselho Tutelar: **30%**, não 50% (Lei 15.231/2025; antes Lei 13.803/2019). | LDB art. 12, VIII |
| e21940 | Carga horária mínima: 800 h (fundamental) e **1.000 h** (médio), por causa da Lei 14.945/2024. | LDB art. 24, I |
| e31076 | Acumulação: "professor com outro técnico ou científico" foi trocado por "outro de qualquer natureza". Alternativa correta e explicação atualizadas. O fundamento segue válido. Única ocorrência no `seed-extra.json` pela busca da expressão. | CF art. 37, XVI, b (EC 138/2025) |
| e30934 | Explicação passa a citar o art. 13 do Decreto 6.029/2007. O enunciado ainda diz que a regra é do Código (o rito do inciso XIX foi revogado). | Decretos 1.171/1994 e 6.029/2007 |
| e30931 | Explicação indica a base: art. 2º do Decreto 1.171 e art. 5º do Decreto 6.029. | idem |
| e20921 | Explicação atribuía ao Tema 6 parâmetros de custeio; reescrita com a tese. | STF, Tema 6 |
| e14489 | Falava em descontos escalonados; hoje é 100% até 80 kWh e nada acima. | Lei 12.212, art. 1º (Lei 15.235/2025) |
| e18042 | Afirmava pagamento bimestral, periodicidade que a lei não traz mais. | Lei 14.237 (Lei 15.348/2026) |
| e22499 | Limite de 50 kWh para indígenas e quilombolas passou a 80 kWh. | Lei 12.212, art. 2º, § 4º (Lei 15.235/2025) |
| e22501 | Desconto progressivo por faixas (até 220 kWh) deixou de existir. | Lei 12.212, art. 1º (Lei 15.235/2025) |
| e22280 | A exceção dizia "títulos da dívida pública para investimentos próprios"; para recursos próprios a lei só admite títulos da União. | LRF, art. 36, parágrafo único |
| e14620 | Incluía a CIDE entre as deduções da RCL, que a lei não prevê. | LRF, art. 2º, IV, a |
| e21167 | Falava em contribuições para a seguridade em geral; só as do art. 195, I, a, e II são deduzidas. | LRF, art. 2º, IV, a |
| e15427 | Mesma generalização sobre as contribuições deduzidas. | LRF, art. 2º, IV, a |
| e18178 | A correta incluía uma exceção inexistente (dívida estadual/municipal refinanciada pela União). | LRF, art. 36 |
| e14628 | A exceção citada não dizia que, para recursos próprios, só títulos da União. | LRF, art. 36, parágrafo único |
| e17778 | Explicação citava o prazo antigo de 31 de maio para os Estados. | LRF, art. 51, § 1º (LC 178/2021) |
| e14651 | Enunciado com redação anterior à EC 102/2019; aviso na explicação. | CF, art. 20, § 1º |
| e15897 | Enunciado com redação anterior à EC 102/2019; aviso na explicação. | CF, art. 20, § 1º |
| e15124 | Correta com o percentual antigo (30%). | Lei 11.947, art. 14 (Lei 15.226/2025) |
| e17485 | Correta com o percentual antigo (30%). | Lei 11.947, art. 14 (Lei 15.226/2025) |
| e15549 | Explicação com o percentual antigo (30%). | Lei 11.947, art. 14 (Lei 15.226/2025) |
| e19727 | Critério de atualização do piso revogado. | Lei 11.738, art. 5º (Lei 15.437/2026) |
| e30766 | Atribuía ao CTN as contribuições especiais e os empréstimos compulsórios. | CTN, art. 5º |
| e30801 | Enunciado histórico (qualificadora); aviso de que hoje é crime autônomo. | Lei 14.994/2024 (não reaberta nesta sessão) |
| e30867 | Lei citada no enunciado está revogada; aviso na explicação. | Lei 14.597/2023, conferido no Planalto |

## 4. Desativações propostas (`desativar-jur-publico.json`)

| id | Motivo |
|---|---|
| e20469 | Enunciado diz "durante quinze anos" (ADCT, art. 42). Desde a EC 89/2015 são 40 anos. Enunciado não é editável. |
| e29873 | Gabarito "um terço" segue o art. 24, p. único, da Lei 8.213, **revogado** pela Lei 13.457/2017. Hoje o art. 27-A manda cumprir metade, que aparece como alternativa errada. |
| e22243 | Gabarito "modalidade 70" é de instituições multigovernamentais; o enunciado não permite decidir entre 71 (contrato de rateio) e 72 (execução delegada), conferidas só de memória. |
| e22502 | Trata do "Auxílio Gás dos Brasileiros" (Lei 14.237/2021), hoje "Auxílio Gás do Povo", com modalidade de gratuidade (MP 1.313/2025, Lei 15.348/2026). A alternativa tida como errada (botijão gratuito) passou a existir. |
| e23058 | Atribui ao art. 26, § 5º, da LDB a "preferência pelo espanhol"; esse parágrafo só prevê a língua inglesa a partir do 6º ano. A preferência pelo espanhol é do ensino médio (art. 35-D, § 3º, outra premissa). |
| e18043 | Enunciado afirma descontos progressivos por faixa de consumo na Tarifa Social. Desde a Lei 15.235/2025 são 100% até 80 kWh e 0% acima. |
| e19186 | Pede a periodicidade do Auxílio Gás prevista em lei (gabarito bimestral). Após a Lei 15.348/2026 a Lei 14.237 não fixa periodicidade bimestral. |
| e20290 | Enunciado pressupõe um segundo critério de baixa renda (renda familiar de até três salários mínimos). O Decreto 11.016/2022, art. 5º, II, só prevê meio salário mínimo per capita. |
| e23326 | Apresenta como vigente o teto de serviços de terceiros do art. 72 da LRF, que valeu só até o término do terceiro exercício seguinte à lei. |
| e26149 | Enunciado distingue a provisão por quem responde pelo programa; o critério usual é ser ou não o mesmo órgão, que o enunciado não informa (provisão ou destaque). |
| e14633 | Enunciado e correta pressupõem consolidação estadual das contas municipais até 31 de maio, revogada pela LC 178/2021 (art. 51, § 1º). |
| e14634 | A correta reproduz o art. 56, caput, da LRF, declarado inconstitucional pelo STF (ADI 2324). |
| e17447 | **Gabarito errado**: marca "autarquias e fundações públicas federais"; o certo, pela própria explicação, é "comunitárias, confessionais e filantrópicas". |
| e17461 | **Gabarito errado**: marca "solicitação verbal do aluno interessado"; o certo, pela própria explicação, é "existência de vagas, mediante processo seletivo". |
| e17471 | **Gabarito errado**: marca "número de alunos por sala apenas"; o certo, pela própria explicação, é "custo aluno-qualidade e insumos indispensáveis". |
| e17474 | **Gabarito errado**: marca "apenas regulamentos internos sem lei alguma"; o certo, pela própria explicação, é "lei específica, admitida a equivalência de estudos conforme normas dos sistemas". |
| e17482 | **Gabarito errado**: marca "cursaram o ensino médio em escolas privadas com bolsa"; o certo, pela própria explicação, é "cursaram integralmente o ensino médio em escolas públicas". |
| e17479 | **Gabarito errado**: diz que a LBI veda a matrícula em escola regular pública; a vedação é a cobrança de valores adicionais (art. 28, § 1º). |
| e30723 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30724 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30726 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30727 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30728 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30729 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30730 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30731 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30732 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30733 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30734 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30735 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30736 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30737 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30738 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30739 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30740 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30741 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30742 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30743 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30744 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30745 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30746 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30747 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30748 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30749 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |
| e30750 | Bloco corrompido: a alternativa marcada como correta é o texto da resposta de outra questão (ou de distrator alheio); a explicação descreve outra resposta. |

## 5. Achados sem alteração (para o coordenador)

- e23934 (LDB art. 24, I): o enunciado diz que 800 horas valem para fundamental e médio. Desatualizado para o médio
  (1.000 h), mas a pergunta é sobre os dias (200), cuja resposta segue certa. Mantida.
- e23718 e e23727: o fundamento cita parágrafo diferente do art. 166-A. Sem efeito sobre o gabarito.
- e22857 e e20676: o fundamento diz art. 117, III, mas "opor resistência injustificada ao andamento de documento e
  processo" é o inciso **IV**. Sem efeito sobre o gabarito.
- e15409 (ADCT art. 35 § 2º): "respectivamente" com três projetos e duas datas. Resposta correta, redação ambígua.
- Campo `fundamento` não pode ser alterado por revisão; os itens acima ficam registrados aqui.
- **Bloco corrompido em Atualidades (e30723, e30724, e30726 a e30750):** 27 questões com alternativas trocadas
  entre si. Parece erro de geração do lote; vale refazê-las na origem e procurar o mesmo defeito nos outros grupos
  (comparar a explicação com a alternativa marcada). Foram para desativação.
- **e17441–e17490 (Educacional):** 6 das 50 com gabarito errado. A explicação de 5 delas aponta a resposta certa.
- Vários distratores trazem frases de enchimento ("alternativa afastada diante...", "hipótese incompatível com a
  disciplina legal aplicável") que entregam a resposta. Não foram reescritos: é forma, não direito.

## 6. O que NÃO foi verificado

- Nenhuma questão do escopo ficou sem leitura, com as ressalvas de profundidade da seção 1 (distratores cortados).
- Fatos de Atualidades (eventos, acordos, geopolítica, datas, premiações) foram julgados só de memória.
- A releitura lei por lei pedida (seção 2) não foi feita.
- Normas infralegais e manuais (Portaria 163/2001 além da modalidade 71, MCASP, PNAB, Calendário de Vacinação,
  Protocolos do MS, NOB/SUAS, Tipificação Nacional, ISO 31000, COSO) foram conferidos só de memória.
- Lei 14.994/2024 (feminicídio, aviso na e30801) não foi aberta na fonte.
- Valores de 2026 do Direito Previdenciário (teto, salário mínimo, alíquotas) não foram recalculados: as questões
  novas dessa matéria não citam valores em reais que dependam do ano.
- O ponto do Cebraspe (e14085–e14087) é de prova real; o gabarito oficial não foi reaberto.
- A suíte completa (`mvn test`, front) não foi rodada depois das últimas correções; só `revisoes.mjs montar` (0 erros).

## 7. Segunda rodada: filtro automático e leitura com o texto inteiro

As seções 1 a 6 descrevem a primeira rodada. Onde divergirem, vale esta.

**Erro da primeira rodada, corrigido:** a revisão da e30766 reescreveu um distrator e deixou duas alternativas corretas
(chegou a entrar na `main`). Agora a revisão altera a alternativa certa.

**Filtro automático** sobre as 18.436 questões do índice 13399 em diante (todas as matérias), comparando explicação,
alternativa marcada, demais alternativas e vizinhas. Alternativas repetidas: nenhuma. Calibrado contra defeitos já
conhecidos: apontou 25 das 27 do bloco e30723–e30750 e 5 das 6 da Educacional; **não é garantia de limpeza**.
Foram olhados 717 suspeitos (enunciado, marcada e a concorrente, cortados) e 165 questões de enunciado "a completar"
(alternativas cortadas em ~95 caracteres); os confirmados foram abertos por inteiro.
O filtro deixou passar explicações que citavam alternativas pela letra errada (e26843, e25859, e26916, e28764 e e28783),
achadas e corrigidas depois, numa busca específica por letras.

**Para o coordenador:** a e23995 tem gabarito errado (marcada "gravíssima"; CTB art. 181, VIII: grave) e **não** foi
incluída na desativação porque `rev-jur-penal-01.json` a revisa (mudou a alternativa 0 e a explicação, mas o gabarito
continua na 1). Retirar essa revisão e desativar.

**Desativações desta rodada (45):**
- e31201, e31204, e31205, e31207, e31208, e31209, e31210, e31211, e31212, e31213, e31214, e31216, e31218, e31221, e31224, e31225: Bloco de conhecimentos pedagógicos com alternativas trocadas: a marcada responde a outra questão.
- e31153: A alternativa marcada traz as finalidades da educação; a pergunta é a faixa etária da educação obrigatória (4 a 17), que não aparece certa em nenhuma.
- e21943: A LDB, art. 47, § 3º, exige frequência na educação superior sem fixar percentual; o 75% atribuído ao dispositivo não existe.
- e18405: Duas corretas: as alternativas 2 e 4 dizem que não há condenação automática da associação.
- e18370: Gabarito errado: o regime protege contra coisa julgada material por falta de provas (alternativa 0, CDC, art. 103).
- e18202: enunciado diz que a DRU alcança impostos; o art. 76 do ADCT (EC 135/2024) não os inclui
- e20431: enunciado aplica o art. 167-A da CF à União; o dispositivo alcança só Estados, DF e Municípios
- e20456: atribui à Lei 11.803/2008 a remuneração da Conta Única pela Selic, que essa lei não estabelece
- e20475: gabarito sem base: o art. 218, §5º, da CF não fixa limite de 0,5%
- e21576: pede a Súmula 545 do STF, cuja exigência de prévia autorização orçamentária está superada
- e22659: enunciado sem pergunta compatível com as alternativas
- e13940: pede o conceito de instituição comunitária do art. 20 da LDB, revogado pela Lei 13.868/2019; comunitária passou a ser categoria própria (art. 19, III)
- e19746: pede o acervo mínimo de um título por aluno (Lei 12.244, art. 2º, parágrafo único), revogado pela Lei 14.837/2024
- e23934: o enunciado afirma carga de oitocentas horas também no ensino médio, superada pela Lei 14.945/2024 (mil horas)
- e21987: cobra a Meta 6 do PNE 2014-2024, encerrado em 31/12/2025 (PNE atual: Lei 15.388/2026)
- e21961: atribui à Lei 14.837/2024 uma lista de conteúdo do acervo que o texto da lei não traz
- e18925: cobra a data de apresentação de precatórios até 2 de abril, superada pela EC 136/2025 (1º de fevereiro)
- e21152: o enunciado diz que a LOA pode autorizar créditos especiais até determinada importância; a Lei 4.320/1964 (art. 7º) e a CF (art. 165, § 8º) só admitem suplementares
- e20895: norma superada: a RDC 327/2019 da Anvisa foi substituída pela RDC 1.015/2026, em vigor desde maio de 2026
- e20280: o enunciado atribui ao art. 6º-C da LOAS um rol de seguranças que a lei não traz (está na PNAS/NOB-SUAS)
- e26640, e26693, e29866, e29871, e29872: carência do salário-maternidade superada: o STF (ADIs 2.110 e 2.111, 2024) declarou inconstitucional a exigência para contribuinte individual, facultativa e segurada especial; o INSS a dispensa para todas (IN 188/2025). Gabarito errado ou segunda alternativa correta.
- e29946: contribuição de 15% sobre nota de cooperativa de trabalho (art. 22, IV) declarada inconstitucional (STF, RE 595.838) e suspensa pela Resolução 10/2016 do Senado.
- e29961: prazo do empregador doméstico passou do dia 7 para o dia 20 (Lei 14.438/2022); o gabarito marca dia 7 e o dia 20 é alternativa.
- e29999: EC 103/2019 mudou o art. 109, § 3º: agora a lei pode autorizar a competência delegada (e a Lei 13.876/2019 a limita pela distância); o enunciado atribui à Constituição a regra antiga.
- e30002: enunciado reproduz o art. 103 da Lei 8.213 na parte declarada inconstitucional (decadência para indeferimento, cancelamento e cessação, ADI 6.096).
- e26720: o enunciado limita a inelegibilidade reflexa ao mesmo cargo, mas o art. 14, § 7º, alcança qualquer cargo na circunscrição; a alternativa sobre o cargo de Vereador também está correta.

**Correções desta rodada (69, em `rev-jur-publico-02.json`):**
- e15885: a correta citava o limite de pessoal do art. 169, que não está entre as ressalvas do art. 160
- e17052: a correta incluía o mínimo de educação, que o art. 160 não prevê
- e19341: a correta afirmava que não houve prorrogação posterior
- e19310: a correta citava os incisos I a III do art. 198, §2º
- e18171: explicação atribuía à CF as vedações da LRF
- e14602: faltava o adicional de setembro (EC 112/2021)
- e15881: faltava o adicional de setembro (EC 112/2021)
- e20441: a correta exigia audiência do Ministério Público, que o §6º não prevê
- e22649: explicação citava o inciso errado
- e23748: a correta exigia lei específica; a LRF admite a autorização na própria LOA
- e23752: a correta incluía ressalva de despesas de capital, que o art. 36 não prevê
- e23746: explicação dizia que os limites da dívida mobiliária iam ao Senado
- e23731: a correta falava em receitas vinculadas, que o art. 13 não menciona
- e15105: explicação citava o PNE anterior (Lei 13.005/2014)
- e15129: afirmava que o Enem não certifica mais o ensino médio
- e16317: carga de 800h superada para o ensino médio
- e17448: explicação citava o art. 23, § 1º (reclassificação)
- e18617: a correta não correspondia ao art. 73
- e15127: explicação citava acervo de um título por aluno, revogado
- e20861: explicação dizia que o novo PNE ainda tramitava
- e23952: explicação citava o art. 35-C
- e23044: explicação citava o art. 36-C, II
- e14211: explicação repetia a destinação à saúde
- e17772: a correta exigia compensação ao Tesouro, que a LRF não prevê
- e17780: a correta falava em repasses a fundo perdido
- e17782: explicação citava a consignação na LOA como se fosse texto do art. 68
- e21183: a correta criava dispensa para organismos internacionais, que não existe no art. 40
- e21175: explicação falava em inclusão posterior da Defensoria, que não consta do art. 20
- e22273: a correta falava em ordem de prioridade entre os três grupos, que o § 2º não estabelece
- e15182: a correta exigia pagamento até o fim do exercício seguinte, requisito que o art. 24 não traz
- e15177: ano da lei da ANS
- e22005: limite antigo de 3 meses e 15 dias superado
- e22014: mínimo de 6 consultas superado pela Rede Alyne
- e26843: explicação citava as letras erradas
- e25859: explicação citava as letras erradas
- e26916: explicação citava a letra errada
- e28764: explicação citava a letra errada
- e28783: explicação citava a letra errada
- e14476: prazo de 24 meses não vale mais para novos casos
- e16887: decreto do CadÚnico citado com número errado
- e16904: distrator atribuía ao Decreto 11.747/2023 (tratado tributário) o Cadastro Único
- e19162: explicação citava o Decreto 11.747/2023, que é tratado tributário
- e19163: explicação citava o Decreto 11.747/2023, que é tratado tributário
- e19184: explicação citava o Decreto 11.747/2023, que é tratado tributário
- e20279: explicação atribuía o rol de seguranças ao art. 6º-C da LOAS
- e18010: explicação atribuía as seguranças à LOAS
- e20284: explicação citava decreto que não criou o programa
- e16892: explicação citava o parágrafo único do art. 2º
- e29046: a correta incluía o tratamento dentro da avaliação de riscos
- e31031: Citava a restituição da redação antiga do art. 133, hoje substituída (Lei 9.527/1997).
- e16120: Citava também o inciso XVII, que trata de outra conduta.
- e16121: Inciso errado (VIII em vez de VII).
- e16129: A Súmula Vinculante 13 fala em servidor da mesma pessoa jurídica, não do mesmo órgão.
- e30836: alternativa correta seguia o texto original; STF fixou oferecimento da denúncia
- e30719: explicação dava a exigência de violação como vigente
- e30842: explicação dava a redação antiga como vigente
- e30690: correta omitia a parte do Maranhão (Nordeste)
- e30667: distrator se denunciava no próprio texto
- e29891: redação da Lei 13.846/2019
- e29957: limite de 50% das diárias revogado
- e29960: prazo do doméstico é dia 20
- e26758: explicação citava hipóteses revogadas
- e26781: sanção mudou com a Lei 13.165/2015
- e26816: partido sem quociente pode disputar sobras
- e24936: ressalva constitucional
- e29981: distrator Selic + multa também estava correto
- e26686: distrator sobre BPC e emprego também estava correto
- e26742: distrator era perda para parte da doutrina
- e29896: regime fechado não está na Constituição

**Leitura com todas as alternativas inteiras** (ativas do escopo, sem as desativadas):

| Matéria | Ativas | Inteiras | Faltam |
|---|---|---|---|
| Direito Financeiro | 572 | 572 | 0 |
| Administração Financeira e Orçamentária | 562 | 562 | 0 |
| Legislação do SUS | 518 | 518 | 0 |
| Direito Assistencial | 502 | 502 | 0 |
| Ética Profissional | 497 | 497 | 0 |
| Legislação Educacional | 450 | 450 | 0 |
| Atualidades | 430 | 430 | 0 |
| Direito Previdenciário | 278 | 278 | 0 |
| Controle Interno e Auditoria | 239 | 239 | 0 |
| Legislação Institucional | 146 | 146 | 0 |
| Direito Eleitoral | 120 | 120 | 0 |
| **Total** | **4314** | **4314** | **0** |

Todas as ativas do escopo foram lidas com enunciado e alternativas inteiros. A explicação foi lida em duas partes: os primeiros 170 caracteres junto com a questão e o restante numa lista à parte, sem a questão ao lado.

**Sobre a primeira rodada:** este relatório dizia que Previdenciário, Eleitoral e Institucional tinham sido lidos com
as alternativas inteiras. **Era falso**: a listagem usada cortava o texto. As três foram relidas por inteiro nesta rodada,
e foi nessa releitura que apareceram várias normas superadas em Previdenciário.

**Para decisão do coordenador:**
- e30867 (Estatuto do Torcedor, revogado pela Lei 14.597/2023): revisada em `rev-jur-publico-01.json` com um aviso na
  explicação. Para tirar do ar, retirar a revisão e desativar.
- `fundamento` errado, que revisão não altera: e16887, e18041, e19162 a e19164 e e19184 citam o Decreto 11.747.
- Distratores com frase de enchimento (e14293 a e14300, e15501 a e15550, e18981 a e19005): defeito de redação não
  corrigido.

- **e30867 (integração, 22/12/2026):** desativada. A pergunta trata do Estatuto do Torcedor (Lei 10.671/2003), revogado pela Lei 14.597/2023.
