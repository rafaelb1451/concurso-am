# Revisão jurídica — grupo "Direito público" (seed-extra, índice ≥ 13399)

Escopo: questões **ativas** e **novas** (id `e<índice>` com índice ≥ 13399, fora de `desativar.json`) das matérias abaixo.
Total no escopo: **4.360** questões. Não existem questões novas de Direito Tributário, Constitucional e Administrativo
no `seed-extra.json` (índice ≥ 13399); as de Atualidades foram olhadas só quando trazem norma.

Arquivos entregues: `backend/revisoes/rev-jur-publico-01.json` (20 questões revisadas),
`backend/revisoes/desativar-jur-publico.json` (5 ids, para o coordenador unir ao `desativar.json`) e este relatório.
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
| Atualidades | 457 | 95 (só as que citam norma) | 362 |
| **Total** | **4.360** | **3.998** | **362** |

"Lidas" tem profundidade diferente. Previdenciário, Eleitoral e Institucional foram lidas inteiras (enunciado e
alternativas), mas as duas primeiras contra conhecimento próprio, salvo os artigos da seção 2 (a e29873 mostra que
isso deixa passar erro). Nas demais, **só o enunciado e a alternativa correta, ambos truncados na listagem**, foram
vistos; os distratores não foram conferidos, salvo nas questões corrigidas. Nas matérias parciais, a seleção foi por heurística:
questões cujo enunciado ou alternativa correta traz número, prazo, percentual, valor, artigo, súmula, tema ou
número de lei/EC/decreto/resolução. Também foram checados à parte os pontos de maior risco de desatualização
(EC 103/2019, EC 108/2020, EC 112/2021, EC 126/2022, EC 132/2023, LC 200/2023, Lei 14.230/2021, Lei 14.945/2024,
LC 187/2021, Lei 15.230/2025).

**Segunda passada ("só lido"):** Controle Interno e Auditoria foi completada com enunciado, alternativa correta e o começo
de cada distrator (40–55 caracteres), contra conhecimento próprio, sem fonte: 180 questões, nenhum erro encontrado. O mesmo foi feito em Ética Profissional (376, com cerca de 35 caracteres por
distrator): nenhum erro encontrado. O truncamento dos distratores não permite garantir que nenhum deles também seja correto.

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

**Pedido e não feito:** releitura, lei por lei, de todas as questões que citam Lei 8.212/8.213 (além dos arts. 24 e 27-A),
EC 103, LRF, Lei 4.320, LOAS, LC 141, Decreto 7.508, Leis 8.112, 12.813, 12.527 e 12.846; e o texto da SV 13 no STF.

## 3. Correções (20 questões, em `rev-jur-publico-01.json`)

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

## 5. Achados sem alteração (para o coordenador)

- e23934 (LDB art. 24, I): o enunciado diz que 800 horas valem para fundamental e médio. Desatualizado para o médio
  (1.000 h), mas a pergunta é sobre os dias (200), cuja resposta segue certa. Mantida.
- e23718 e e23727: o fundamento cita parágrafo diferente do art. 166-A. Sem efeito sobre o gabarito.
- e22857 e e20676: o fundamento diz art. 117, III, mas "opor resistência injustificada ao andamento de documento e
  processo" é o inciso **IV**. Sem efeito sobre o gabarito.
- e15409 (ADCT art. 35 § 2º): "respectivamente" com três projetos e duas datas. Resposta correta, redação ambígua.
- Campo `fundamento` não pode ser alterado por revisão; os itens acima ficam registrados aqui.

## 6. O que NÃO foi verificado

- **1.921 questões** não foram lidas: 262 de Direito Financeiro, 338 de AFO, 372 de Assistencial, 266 de Educacional,
  321 de SUS e 362 de Atualidades. Entre elas há questões conceituais que podem ter erro; não houve checagem de "uma
  única alternativa correta".
- A lista completa dos ids não lidos, por matéria, está em [publico-nao-verificadas.json](publico-nao-verificadas.json).
- Em Atualidades, as questões sobre fatos (eventos, acordos, geopolítica) não foram checadas.
- Normas infralegais e manuais (Portaria 163/2001 além da modalidade 71, MCASP, PNAB, Calendário de Vacinação,
  Protocolos do MS, NOB/SUAS, Tipificação Nacional, ISO 31000, COSO) foram conferidos só de memória.
- Valores de 2026 do Direito Previdenciário (teto, salário mínimo, alíquotas) não foram recalculados: as questões
  novas dessa matéria não citam valores em reais que dependam do ano.
- O ponto do Cebraspe (e14085–e14087) é de prova real; o gabarito oficial não foi reaberto.
