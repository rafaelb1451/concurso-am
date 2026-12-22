# Revisão jurídica — bloco penal

Datas: 21 e 22/12/2026. Escopo: questões autorais novas do `seed-extra.json` (índice 13399 em diante, id `e<índice>`), ativas no início da revisão, nas matérias abaixo.

## Ação pendente para quem for integrar

`tools/revisoes.mjs` lê só `desativar.json`. Das 27 questões de `backend/revisoes/desativar-jur-penal.json`, 14 já estão em `desativar.json` e **13 ainda estão no ar**: e26472, e30308, e30309, e16448, e23995, e16425, e19453, e21684, e21728, e25521, e29215, e29719, e30220. É preciso juntar esses ids e rodar `node tools/revisoes.mjs montar`.

## Totais

| Matéria | Novas no escopo | Lidas com texto inteiro | Lidas só com texto cortado | Corrigidas | Desativação |
|---|---|---|---|---|---|
| Criminalística | 495 | 85 | 410 | 22 | 1 |
| Direito Penal Militar | 541 | 0 | 541 | 22 | 6 |
| Direito Processual Penal Militar | 508 | 399 | 109 | 51 | 5 |
| Legislação de Trânsito | 564 | 438 | 126 | 46 | 7 |
| Medicina Legal | 776 | 158 | 618 | 37 | 3 |
| Direitos Humanos | 360 | 230 | 130 | 5 | 1 |
| Legislação Penal Especial | 280 | 278 | 2 | 16 | 4 |
| Direito da Criança e do Adolescente | 99 | 99 | 0 | 3 | 0 |
| Direito Penal e Direito Processual Penal | 0 | 0 | 0 | 0 | 0 |
| **Total** | **3623** | **1687** | **1936** | **202** | **27** |

## O que foi e o que não foi lido

**Texto inteiro (alternativas e explicação):** fora de Direito Penal Militar, todas as questões ainda ativas cujo fundamento, enunciado ou alternativa correta cita número ou artigo (1687 no total). Procurou-se segunda alternativa correta, explicação contra o gabarito, norma ou súmula superada e pena desatualizada. A fonte oficial foi aberta só onde houve suspeita; o resto foi julgado pela leitura.

**Só com texto cortado, sem releitura:**

- Direito Penal Militar: enunciado e as cinco alternativas cortados em cerca de 70 a 200 caracteres; explicação só nas suspeitas.
- Conceituais (sem número nem artigo) das demais matérias: enunciado e alternativas erradas cortados. Pode haver distrator também certo.

**Enchimento nos distratores:** várias alternativas terminam com frases genéricas que só alongam o texto ("sem que a legislação aplicável preveja qualquer ressalva", "conforme o regime jurídico previsto para a hipótese" etc.). Parte foi limpa no commit desta rodada; **outras continuam** no banco. Não mudam o gabarito.

**Súmulas do STJ 38, 536, 542, 588 e 589:** teor conferido em fonte oficial do STJ (38, 536, 588 e 589 em arquivocidadao.stj.jus.br; 542 na notícia de 01/09/2015 em www.stj.jus.br).

**Outras conferências na fonte:** CPM após a Lei 14.688/2023; CPPM (arts. 79, 88, 91, 263, 264, 270, 516, 618, 619); CTB (arts. 181, 284 a 286); LC 75/1993, art. 121; STF, Temas 506 e 1.200; ECA com as Leis 15.240, 15.487 e 15.555; LEP com as Leis 15.295/2025 e 15.402/2026; Lei 10.559/2002, art. 12; alterações de 2025 e 2026 das Leis 11.343, 10.826, 12.850, 9.455, 9.099, 9.296, 11.340 e 8.072.

**Não conferido:** Res. CONTRAN 798/2020 só em normasbrasil.com.br. Questões de prova foram tratadas como de gabarito oficial, salvo o e14104. A suíte do Maven não foi rodada nesta rodada.

## Correções (`backend/revisoes/rev-jur-penal-01.json` e `-02.json`; a 02 substitui a 01 no mesmo id)

Nenhum gabarito nem ordem de alternativas mudou.

| id | matéria | o que mudou | explicação nova (diz o que estava errado) | fonte |
|---|---|---|---|---|
| e13687 | Direito Penal Militar | alternativa A e explicação | O art. 55 do CPM, com a redação da Lei nº 14.688/2023, enumera como penas principais a morte (só em guerra declarada, CF, art. 5º, XLVII, a), a reclusão, a detenção, a prisão e o impedimento. As antigas alíneas f e g (suspensão do exercício do posto, graduação, cargo ou função, e reforma) foram revogadas, e demissão e exclusão nunca foram penas principais. As penas do Código Penal comum (multa, restritivas de direitos) não são penas principais do CPM, e advertência e repreensão são sanções disciplinares. | CPM art. 55 (Planalto, compilado) |
| e19414 | Direito Penal Militar | alternativa E e explicação | CF, art. 125, §§ 4º e 5º: à Justiça Militar estadual compete julgar os policiais e bombeiros militares nos crimes militares definidos em lei e as ações judiciais contra atos disciplinares. O juiz de direito do juízo militar julga, singularmente, os crimes militares cometidos contra civis e essas ações; os demais crimes militares são julgados pelo Conselho de Justiça, sob a presidência do juiz de direito. Civil não é julgado na Justiça Militar estadual, e os crimes dolosos contra a vida de civil cometidos por militar estadual vão ao Tribunal do Júri. | CF art. 125 §§ 4º e 5º |
| e22716 | Direito Penal Militar | alternativa D e explicação | O art. 55 do CPM, na redação da Lei nº 14.688/2023, lista como penas principais a morte, a reclusão, a detenção, a prisão e o impedimento; a suspensão do exercício do posto, graduação, cargo ou função e a reforma (antigas alíneas f e g) foram revogadas. Não se resume ao CP comum, a sanções disciplinares, multa/serviço comunitário ou exílio/trabalhos forçados. | CPM art. 55 |
| e22723 | Direito Penal Militar | alternativa A e explicação | CPM, art. 102: a condenação da praça a pena privativa de liberdade superior a dois anos importa sua exclusão das Forças Armadas. A Constituição (art. 142, § 3º, VI e VII) trata do oficial, que só perde o posto e a patente se julgado indigno ou incompatível por tribunal militar; para a praça a exclusão decorre da lei penal militar. Não mantém direitos, não é promovida, não vai à reserva integral nem só suspende 30 dias. | CPM art. 102; CF art. 142 §3º VI-VII |
| e21657 | Direito Penal Militar | só explicação | A Lei nº 14.688/2023 acrescentou ao art. 121 do CPM o parágrafo único: será admitida ação privada se a ação pública não for intentada no prazo legal. O CPM e o CPPM não fixam o prazo da queixa subsidiária; aplica-se, por analogia (CPPM, art. 3º, a), o prazo de seis meses do CPP (art. 38), contado do dia em que se esgotou o prazo para o Ministério Público oferecer a denúncia. Não corre da data do fato enquanto o MP tem prazo, não é de um ano nem de trinta dias e está sujeita à decadência e à prescrição. | CPM art. 121 p.u.; CPP art. 38 |
| e27058 | Direito Penal Militar | alternativa D e explicação | CPM, art. 84, com a redação da Lei nº 14.688/2023: a execução da pena privativa de liberdade não superior a 2 anos pode ser suspensa por 3 a 5 anos, se de reclusão, e por 2 a 4 anos, se de detenção, presentes os requisitos legais. (O prazo de 2 a 6 anos era o da redação anterior.) A concessão cabe ao juízo, não ao comandante, não é prazo fixo de um ano, não alcança pena superior a dois anos (salvo a hipótese etária ou de saúde do § 2º) e não é vedada em tempo de paz. | CPM art. 84 |
| e13702 | Direito Processual Penal Militar | alternativa B e explicação | CPPM, art. 20: o inquérito deve terminar em 20 dias, se o indiciado estiver preso (contados da execução da ordem de prisão), ou em 40 dias, se solto (contados da instauração). O prazo de 40 dias pode ser prorrogado por mais 20 pela autoridade militar superior (art. 20, § 1º), se pendentes exames, perícias ou diligências indispensáveis. Não são os prazos do CPP (10/30) nem os da denúncia (5/15, art. 79). | CPPM art. 20 |
| e17170 | Direito Processual Penal Militar | só explicação | Correta: na Justiça Militar da União, o juiz federal da Justiça Militar julga singularmente os civis acusados de crimes militares (art. 30, I-B, da Lei nº 8.457/1992, na redação da Lei nº 13.774/2018 — e não da Lei nº 13.491/2017, que ampliou o conceito de crime militar do art. 9º, II, do CPM), além das ações contra atos disciplinares. Os militares são julgados pelos Conselhos de Justiça, presididos pelo juiz federal. Os crimes dolosos contra a vida de civis cometidos por militares estaduais vão ao Tribunal do Júri. | Lei 8.457/1992 art. 30 (Lei 13.774/2018) |
| e22770 | Direito Processual Penal Militar | só explicação | O art. 17 do CPPM permite ao encarregado do IPM manter incomunicável o indiciado preso por no máximo três dias; as demais alternativas trazem prazos que o código não prevê. Atenção: a incomunicabilidade do preso é de duvidosa recepção pela CF/88 (art. 5º, LXII e LXIII; art. 136, § 3º, IV, que a veda até no estado de defesa; Lei nº 8.906/1994, art. 7º, III), e a prática atual é não a aplicar; a questão cobra a letra do art. 17. | CPPM art. 17; CF art. 136 §3º IV |
| e26546 | Legislação Penal Especial | alternativa A, B, C, D, E e explicação | Súmula 38 do STJ: compete à Justiça Estadual comum, na vigência da Constituição de 1988, o processo por contravenção penal, ainda que praticada em detrimento de bens, serviços ou interesse da União ou de suas entidades (CF, art. 109, IV, que exclui as contravenções da competência federal). Os Juizados Especiais Federais também não processam contravenções. | Súmula 38 STJ; CF art. 109, IV |
| e30339 | Legislação Penal Especial | alternativa C e explicação | LEP, art. 112, VIII, na redação da Lei nº 15.358/2026: o reincidente em crime hediondo ou equiparado com resultado morte deve cumprir 85% da pena para progredir de regime, vedado o livramento condicional (antes, 70%, pela Lei nº 13.964/2019). O reincidente em hediondo sem resultado morte cumpre 80% (inciso VII, antes 60%) e o primário em hediondo, 70% (inciso V, antes 40%). Os demais percentuais da alternativa não correspondem ao inciso VIII. | LEP art. 112 (Planalto compilado, Lei 15.358/2026) |
| e18690 | Legislação de Trânsito | alternativa E e explicação | CTB, art. 231, VII: transitar com lotação excedente é infração de trânsito, sujeita a multa e retenção do veículo. Não há tolerância de um passageiro, exceção para horários de pico nem responsabilização exclusiva dos passageiros, e a conduta não é, por si só, crime. | CTB art. 231 (Planalto) |
| e16438 | Legislação de Trânsito | alternativa C e explicação | CTB, art. 303, § 1º: a pena da lesão culposa aumenta de um terço à metade nas hipóteses do art. 302, § 1º (sem habilitação, em faixa de pedestres ou calçada, omissão de socorro, transporte de passageiros no exercício da profissão). A influência de álcool não é causa de aumento: com lesão grave ou gravíssima, qualifica o crime (art. 303, § 2º). | CTB arts. 302 e 303 (Planalto) |
| e17559 | Legislação de Trânsito | alternativa D e explicação | CTB, art. 165-B (redação da Lei nº 14.599/2023): a infração é gravíssima, com multa (cinco vezes); na reincidência em até 12 meses, multa (dez vezes) e suspensão do direito de dirigir. Para quem exerce o dever do art. 148-A, § 2º, a infração se configura após o 30º dia do vencimento do prazo. | CTB art. 165-B (Planalto) |
| e15225 | Legislação de Trânsito | alternativa E e explicação | CTB, art. 218, III (redação da Lei nº 14.071/2020): exceder a velocidade em mais de 50% é infração gravíssima, com multa (três vezes) e suspensão do direito de dirigir. Não há cassação nem advertência. | CTB art. 218 (Planalto) |
| e19852 | Legislação de Trânsito | alternativa D e explicação | CTB, art. 250, I, d (redação da Lei nº 14.071/2020): deixar de manter acesa a luz baixa de dia em motocicletas, motonetas e ciclomotores é infração média, com multa. O antigo art. 244, IV, que tratava a conduta como gravíssima, foi revogado. | CTB arts. 244 e 250 (Planalto) |
| e18722 | Legislação de Trânsito | alternativa B e explicação | CTB, art. 257, § 8º (redação da Lei nº 14.229/2021): não identificado o infrator no prazo do § 7º e sendo o veículo de pessoa jurídica, lavra-se nova multa ao proprietário, mantida a originada pela infração, no valor de duas vezes o da multa originária. Não há prisão, cassação de alvará nem pontuação para sócios. | CTB art. 257 (Planalto) |
| e22039 | Legislação de Trânsito | alternativa E e explicação | CTB, art. 182, XI (incluído pela Lei nº 14.071/2020): parar sobre ciclovia ou ciclofaixa é infração grave, com multa. Estacionar sobre ciclovia ou ciclofaixa também é grave (art. 181, VIII), com remoção do veículo. | CTB art. 182 (Planalto) |
| e22041 | Legislação de Trânsito | alternativa D e explicação | CTB, art. 182, X: parar em local e horário proibidos especificamente pela sinalização (Proibido Parar) é infração média, com multa. Não há medida de remoção nem suspensão do direito de dirigir. | CTB art. 182 (Planalto) |
| e22043 | Legislação de Trânsito | só explicação | CTB, art. 193: transitar sobre marcas de canalização (entre outros locais, como calçadas, ciclovias e acostamentos) é infração gravíssima, com multa (três vezes). O art. 188 trata de outra conduta: transitar ao lado de outro veículo, perturbando o trânsito (infração média). | CTB arts. 188 e 193 (Planalto) |
| e22046 | Legislação de Trânsito | alternativa E e explicação | CTB, art. 200: ultrapassar pela direita veículo de transporte coletivo ou de escolares parado para embarque ou desembarque, salvo quando houver refúgio de segurança para o pedestre, é infração gravíssima, com multa. | CTB art. 200 (Planalto) |
| e22052 | Legislação de Trânsito | alternativa D e explicação | CTB, art. 216: entrar ou sair de área lindeira sem estar adequadamente posicionado e sem as precauções com a segurança de pedestres e de outros veículos é infração média, com multa. | CTB art. 216 (Planalto) |
| e22059 | Legislação de Trânsito | só explicação | CTB, art. 230, XVIII: conduzir veículo em mau estado de conservação, comprometendo a segurança (como freios, direção ou suspensão defeituosos), é infração grave, com retenção para regularização. Defeito no sistema de iluminação ou sinalização, ou lâmpadas queimadas, é o inciso XXII, infração média. | CTB art. 230 (Planalto) |
| e22060 | Legislação de Trânsito | só explicação | CTB, art. 180: ter o veículo imobilizado na via por falta de combustível é infração média, com multa e remoção do veículo. | CTB art. 180 (Planalto) |
| e22063 | Legislação de Trânsito | alternativa A e explicação | CTB, art. 239: retirar do local veículo legalmente retido para regularização, sem permissão da autoridade ou de seus agentes, é infração gravíssima, com multa (sem fator multiplicador) e, no texto do artigo, apreensão e remoção do veículo. | CTB art. 239 (Planalto) |
| e22067 | Legislação de Trânsito | alternativa D e explicação | CTB, art. 246: deixar de sinalizar obstáculo à livre circulação e à segurança, ou obstaculizar a via indevidamente, é infração gravíssima, com multa agravada em até cinco vezes, a critério da autoridade de trânsito, conforme o risco. | CTB art. 246 (Planalto) |
| e22073 | Legislação de Trânsito | só explicação | CTB, art. 247: deixar de conduzir pelo bordo da pista, em fila única, os veículos de tração animal, quando não houver acostamento ou faixa própria, é infração média, com multa. O CTB se aplica também aos veículos não motorizados. | CTB art. 247 (Planalto) |
| e20958 | Legislação de Trânsito | alternativa E e explicação | CTB, art. 242: fazer falsa declaração de domicílio para registro, licenciamento ou habilitação é infração gravíssima, punida com multa; o dispositivo não prevê suspensão do direito de dirigir. A conduta pode ainda configurar crime de falsidade. | CTB art. 242 (Planalto) |
| e27184 | Legislação de Trânsito | alternativa D e explicação | CTB, art. 40, I e § 2º (redação da Lei nº 14.071/2020): a luz baixa é obrigatória à noite; de dia, nas rodovias de pista simples fora dos perímetros urbanos, os veículos sem luzes de rodagem diurna devem mantê-la acesa (há ainda a obrigação em túneis, chuva, neblina ou cerração). Não se exige mais luz baixa em qualquer rodovia a qualquer hora. | CTB arts. 40 e 250 (Planalto) |
| e27218 | Legislação de Trânsito | só explicação | CTB, art. 244, V (redação da Lei nº 14.071/2020): é infração gravíssima, com multa e suspensão do direito de dirigir, transportar em motocicleta criança menor de 10 anos ou que não tenha condições de cuidar da própria segurança. A criança menor de sete anos está abrangida (o limite anterior do Código era de sete anos). | CTB art. 244 (Planalto) |
| e18704 | Legislação de Trânsito | alternativa D e explicação | CTB, art. 181, XIII: estacionar onde houver sinalização horizontal delimitadora de ponto de embarque ou desembarque de transporte coletivo (ou, na falta dela, a menos de dez metros antes e depois do marco do ponto) é infração média, com multa e remoção do veículo. Pisca-alerta e horário não autorizam a conduta. | CTB art. 181 (Planalto) |
| e18705 | Legislação de Trânsito | alternativa E e explicação | CTB, art. 30, I e II: o condutor que percebe o propósito de outro de ultrapassá-lo não deve acelerar a marcha, esteja na faixa da esquerda (caso em que deve deslocar-se para a direita) ou nas demais. O art. 199 trata de outra conduta: ultrapassar pela direita. | CTB arts. 30, 198 e 199 (Planalto) |
| e17877 | Criminalística | alternativa B e explicação | LEP, art. 9º-A, na redação da Lei nº 15.295/2025: o condenado à pena de reclusão em regime inicial fechado será obrigatoriamente submetido à identificação do perfil genético, por ocasião do ingresso no estabelecimento prisional. A redação anterior limitava a coleta a condenados por crimes violentos graves e a certos crimes hediondos. Não alcança pessoas abordadas na rua, testemunhas, vítimas nem servidores. | LEP art. 9º-A (Planalto) |
| e17680 | Medicina Legal | alternativa E e explicação | LEP, art. 9º-A, na redação da Lei nº 15.295/2025: a identificação do perfil genético é obrigatória para o condenado à pena de reclusão em regime inicial fechado, no ingresso no estabelecimento prisional, com sigilo e finalidade restrita à identificação. A redação anterior limitava a coleta a condenados por crimes violentos graves e a certos crimes hediondos. | LEP art. 9º-A (Planalto) |
| e23241 | Medicina Legal | alternativa A, C e explicação | LEP, art. 9º-A, na redação da Lei nº 15.295/2025: a coleta é obrigatória para o condenado à pena de reclusão em regime inicial fechado, por ocasião do ingresso no estabelecimento prisional. Não alcança contravenções nem infrações administrativas, que não geram pena de reclusão. | LEP art. 9º-A (Planalto) |
| e29711 | Direitos Humanos | só explicação | Na ADC 41, o STF julgou constitucional a reserva de vagas da Lei nº 12.990/2014 e admitiu a heteroidentificação como complemento da autodeclaração, com respeito à dignidade e ao contraditório. Atenção: a Lei nº 12.990/2014 foi revogada pela Lei nº 15.142/2025, que passou a reservar 30% das vagas a pessoas pretas e pardas, indígenas e quilombolas. | Lei 15.142/2025 (Planalto) |
| e16437 | Legislação de Trânsito | alternativa C e explicação | Código Penal, art. 311 (redação da Lei nº 14.562/2023): adulterar, remarcar ou suprimir número de chassi, monobloco, motor, placa ou qualquer sinal identificador de veículo, sem autorização, é crime punido com reclusão, de três a seis anos, e multa. O art. 311 do CTB trata de outra conduta: trafegar em velocidade incompatível com a segurança. | CP art. 311 e CTB art. 311 (Planalto) |
| e15957 | Direito Penal Militar | alternativa C e explicação | O art. 55 do CPM, na redação da Lei nº 14.688/2023, lista como penas principais a morte, a reclusão, a detenção, a prisão e o impedimento. A suspensão do exercício do posto e a reforma (antigas alíneas f e g) foram revogadas. Perda do posto, exclusão das Forças Armadas e suspensão dos direitos políticos são penas acessórias (art. 98). | CPM art. 55 |
| e27027 | Direito Penal Militar | alternativa D e explicação | O art. 55 do CPM, na redação da Lei nº 14.688/2023, lista como penas principais a morte, a reclusão, a detenção, a prisão e o impedimento (a suspensão do exercício do posto e a reforma foram revogadas). A perda de posto e patente é pena acessória (art. 98). | CPM art. 55 |
| e21649 | Direito Penal Militar | só explicação | As penas principais do CPM são morte, reclusão, detenção, prisão e impedimento (art. 55, na redação da Lei nº 14.688/2023, que revogou a suspensão do exercício do posto e a reforma). Não há penas restritivas de direitos nem multa como pena principal autônoma, e o impedimento não foi revogado. | CPM art. 55 |
| e17139 | Direito Penal Militar | alternativa D e explicação | O art. 98 do CPM lista as penas acessórias, entre elas a exclusão das Forças Armadas, a perda de posto e patente, a indignidade para o oficialato e a suspensão dos direitos políticos. Não há prisão perpétua, trabalho forçado, banimento nem confisco geral. | CPM art. 98 |
| e17142 | Direito Penal Militar | alternativa B e explicação | CPM, art. 180: evadir-se, ou tentar evadir-se, o preso ou internado usando violência contra a pessoa, com pena de detenção de um a dois anos, além da correspondente à violência. A fuga de preso do art. 178 é outra figura, a de quem promove ou facilita a fuga. | CPM arts. 178 e 180 |
| e17124 | Direito Penal Militar | alternativa D e explicação | CPM, art. 35: se o agente supõe lícito o fato por ignorância ou erro de interpretação da lei, escusáveis, a pena pode ser atenuada ou substituída por outra menos grave, salvo em crime que atente contra o dever militar. Diferente do art. 21 do Código Penal, não há isenção de pena. | CPM art. 35 |
| e21646 | Direito Penal Militar | alternativa C e explicação | CPM, art. 35: o erro de direito escusável permite atenuar a pena ou substituí-la por outra menos grave, salvo em crime que atente contra o dever militar. O CPM não isenta de pena, ao contrário do art. 21 do Código Penal comum. | CPM art. 35 |
| e17147 | Direito Penal Militar | alternativa B e explicação | CPM, art. 303: apropriar-se de dinheiro, valor ou bem móvel, público ou particular, de que tem a posse ou detenção em razão do cargo ou comissão é peculato, com pena de reclusão de três a quinze anos. Não há subtração, violência nem fraude. | CPM art. 303 |
| e18283 | Direito Penal Militar | alternativa C e explicação | CPM, art. 125, VII, na redação da Lei nº 14.688/2023: a prescrição ocorre em três anos se o máximo da pena é inferior a um ano. Se o máximo for igual a um ano, o prazo é de quatro anos (inciso VI). | CPM art. 125 |
| e21663 | Direito Penal Militar | alternativa E e explicação | CPM, art. 242, § 3º: se, para praticar o roubo ou assegurar a impunidade ou a detenção da coisa, o agente ocasiona dolosamente a morte de alguém, a pena é de reclusão de quinze a trinta anos, ainda que a lesão patrimonial não se consume. O próprio CPM prevê a figura. | CPM art. 242, § 3º |
| e21632 | Direito Penal Militar | alternativa D e explicação | CPM, art. 279: dirigir veículo motorizado, sob administração militar, na via pública, em estado de embriaguez, com detenção de três meses a um ano. A norma militar especial alcança a viatura oficial, além da repercussão disciplinar. | CPM art. 279 |
| e21675 | Direito Penal Militar | alternativa B e explicação | CPM, art. 297: deixar o médico militar, no exercício da função, de denunciar à autoridade pública doença cuja notificação é compulsória, com detenção de seis meses a dois anos. O CPM tem tipo próprio, semelhante ao art. 269 do Código Penal. | CPM art. 297 |
| e21686 | Direito Processual Penal Militar | alternativa C e explicação | CPPM, art. 516, q: cabe recurso em sentido estrito da decisão que não receber a apelação ou recurso. O CPPM não prevê carta testemunhável. A apelação ataca sentença, o agravo de instrumento é do processo civil e os embargos de declaração só esclarecem a decisão. | CPPM art. 516, q |
| e21692 | Direito Processual Penal Militar | alternativa D e explicação | CPPM, art. 268: a menagem concedida em residência ou cidade não é levada em conta no cumprimento da pena. Não é verdade, portanto, que todo tempo de menagem se compute, nem que a regra dependa do posto do condenado. | CPPM art. 268 |
| e14771 | Direito Processual Penal Militar | alternativa A e explicação | CPPM, art. 65: o assistente pode propor meios de prova, requerer perguntas às testemunhas, apresentar quesitos, juntar documentos, arrazoar os recursos do Ministério Público e participar do debate oral. O § 1º veda que ele interponha recursos, salvo contra o despacho que indeferir a assistência. | CPPM art. 65 |
| e14786 | Direito Processual Penal Militar | alternativa B, D e explicação | CPPM, art. 516, d, h e i: cabe recurso em sentido estrito da decisão que não receber a denúncia, que decretar ou não a prisão preventiva ou a revogar, e que conceder ou negar a menagem. O habeas corpus não está no rol. Sentença de mérito é atacada por apelação. | CPPM art. 516 |
| e15241 | Legislação de Trânsito | alternativa A e explicação | A Resolução CONTRAN nº 798/2020 exige que o medidor fixo seja precedido da placa de velocidade máxima (R-19) e veda instalá-lo de modo velado ou não ostensivo. Ela não exige placa informando que há radar. O medidor passa por verificação metrológica. | Res. CONTRAN 798/2020, arts. 6º e 10 (texto em normasbrasil.com.br) |
| e19408 | Direito Penal Militar | alternativa E e explicação | O Código Penal Militar não tem tipo próprio de fraude à execução. A figura é da lei penal comum (CP, art. 179) e só é crime militar por extensão, nas hipóteses do art. 9º do CPM. | CPM sem tipo próprio; CP art. 179 |
| e19420 | Direito Penal Militar | alternativa E e explicação | O Código Penal Militar não tem tipo próprio de fraude processual. A inovação artificiosa é prevista no CP, art. 347, e só é crime militar por extensão, nas hipóteses do art. 9º do CPM. | CPM sem tipo próprio; CP art. 347 |
| e17159 | Direito Penal Militar | só explicação | Exercício arbitrário das próprias razões é crime do CP, art. 345, contra a administração da justiça. O Código Penal Militar não tem tipo próprio: a conduta só é militar por extensão, nas hipóteses do art. 9º do CPM. | CP art. 345; CPM sem tipo próprio |
| e17154 | Direito Penal Militar | só explicação | Disparo de arma de fogo em lugar habitado é crime da Lei nº 10.826/2003, art. 15. O Código Penal Militar não tem tipo próprio: a conduta pode ser crime militar por extensão (CPM, art. 9º). | CPM sem tipo próprio; Lei 10.826, art. 15 de memória |
| e14793 | Direito Processual Penal Militar | alternativa C, E e explicação | CPM, art. 86: a suspensão é revogada por condenação irrecorrível por crime doloso ou pela falta injustificada de reparação do dano. Pode ser revogada se o condenado descumprir obrigação da sentença ou, sendo militar, for punido por infração disciplinar grave. | CPM art. 86 |
| e15222 | Legislação de Trânsito | só explicação | CTB, art. 148-A: o exame é exigido dos condutores das categorias C, D e E para obter e renovar a habilitação. Desde a Lei nº 15.153/2025 (§ 10), também é exigido na primeira habilitação (permissão para dirigir) nas categorias A e B, mas não na renovação delas. | CTB art. 148-A, § 10 |
| e21274 | Criminalística | alternativa D e explicação |  | só leitura (digitação) |
| e19937 | Medicina Legal | alternativa D e explicação | Na distinção mais usada, eletroplessão é o conjunto dos efeitos da eletricidade artificial, fatais ou não, e eletrocussão designa a morte por ela causada (ou a execução em cadeira elétrica). Fulminação e fulguração referem-se à eletricidade natural (raio). | só leitura (doutrina, sem fonte aberta) |
| e21033 | Medicina Legal | alternativa D e explicação | O índice medular é o critério clássico: no pelo humano a medula é fina, fragmentada ou ausente; no animal costuma ser larga e contínua. O padrão das escamas cuticulares também ajuda. | só leitura (doutrina, sem fonte aberta) |
| e29276 | Medicina Legal | alternativa E e explicação | A perícia antropológica informa a cultura, os costumes e a compreensão da ilicitude pelo acusado indígena, sem vincular o juiz (Resolução CNJ nº 287/2019). A antiga classificação por grau de integração, do Estatuto do Índio, é criticada como incompatível com o art. 231 da Constituição. | Res. CNJ 287/2019 e CF art. 231, de memória |
| e26547 | Legislação Penal Especial | alternativa B, C, D, E e explicação |  | leitura |
| e26548 | Legislação Penal Especial | alternativa A, B, C, D e explicação |  | leitura |
| e26549 | Legislação Penal Especial | alternativa A, B, C, D e explicação |  | leitura |
| e26574 | Legislação Penal Especial | alternativa A, C, D, E e explicação | LEP, art. 126, § 1º: um dia de pena a cada doze horas de frequência escolar, divididas em no mínimo três dias, e um dia de pena a cada três dias de trabalho. | leitura |
| e26579 | Legislação Penal Especial | alternativa A, C, D e explicação |  | leitura |
| e26581 | Legislação Penal Especial | alternativa A, B, E e explicação |  | leitura |
| e26582 | Legislação Penal Especial | alternativa A, C, E e explicação |  | leitura |
| e26586 | Legislação Penal Especial | alternativa B, D, E e explicação |  | leitura |
| e26471 | Legislação Penal Especial | só explicação | A posse de droga para consumo pessoal não admite pena privativa de liberdade: as sanções do art. 28 são advertência, prestação de serviços à comunidade e medida educativa. Quanto à cannabis, o STF (Tema 506) afastou o caráter penal: cabem só a advertência e a medida educativa, em procedimento não penal. | leitura |
| e26540 | Legislação Penal Especial | só explicação | Pela Lei nº 12.850/2013, art. 4º, § 4º, o Ministério Público pode deixar de oferecer denúncia se o colaborador não for o líder da organização e for o primeiro a prestar efetiva colaboração. Desde a Lei nº 13.964/2019, exige-se ainda que o acordo trate de infração de cuja existência não se tinha prévio conhecimento. | leitura |
| e30246 | Legislação Penal Especial | só explicação | ECA, art. 241-D: é crime aliciar, assediar, convidar, instigar ou constranger, por qualquer meio, menor de 14 anos, com o fim de praticar ato libidinoso (redação da Lei nº 15.487/2026, que antes falava em criança e exigia meio de comunicação). Não depende de o encontro acontecer. | leitura |
| e27348 | Direito da Criança e do Adolescente | só explicação | O aliciamento com o fim de praticar ato libidinoso é crime do ECA (art. 241-D), e o consentimento da vítima é irrelevante. Desde a Lei nº 15.487/2026 o tipo alcança o menor de 14 anos, por qualquer meio, e não só a criança. | leitura |
| e27278 | Direito da Criança e do Adolescente | só explicação | A Constituição (art. 7º, XXXIII) proíbe qualquer trabalho a menores de 16 anos, salvo na condição de aprendiz, a partir dos 14. O texto do art. 60 do ECA, que fala em 14 anos, está superado por ela. A autorização dos pais não afasta a proibição. | leitura |
| e30244 | Legislação Penal Especial | só explicação | O art. 241-A do ECA pune oferecer, trocar, disponibilizar, transmitir, distribuir, publicar ou divulgar, por qualquer meio, inclusive sistema de informática ou telemático, registro que contenha violência sexual contra criança ou adolescente, o que abrange a cena de sexo explícito (redação da Lei nº 15.487/2026). | leitura |
| e30249 | Legislação Penal Especial | só explicação | O art. 244-A do ECA pune submeter criança ou adolescente à exploração sexual, se o fato não constituir crime mais grave, e estende as mesmas penas ao proprietário, gerente ou responsável pelo local em que se verifique a submissão. A cassação da licença do estabelecimento é efeito obrigatório da condenação. | leitura |
| e30250 | Legislação Penal Especial | só explicação | O art. 241-C do ECA pune simular a participação de criança ou adolescente em conteúdo de violência sexual por adulteração, montagem ou modificação de imagem, inclusive com inteligência artificial (redação da Lei nº 15.487/2026). Incorre nas mesmas penas quem vende, disponibiliza, divulga, adquire, possui ou armazena o material. | leitura |
| e27277 | Direito da Criança e do Adolescente | só explicação | ECA, art. 56: os dirigentes de estabelecimentos de educação básica comunicam ao Conselho Tutelar os maus-tratos envolvendo alunos, a reiteração de faltas injustificadas e a evasão escolar (esgotados os recursos escolares), os elevados níveis de repetência e, desde a Lei nº 15.240/2025, a negligência, o abuso ou o abandono. | leitura |
| e19829 | Legislação de Trânsito | alternativa C e explicação |  | leitura |
| e17564 | Legislação de Trânsito | alternativa D e explicação | CTB, art. 252, parágrafo único: segurar ou manusear telefone celular ao dirigir é infração gravíssima. Utilizar o telefone sem segurá-lo ou manuseá-lo enquadra-se no inciso VI, infração média. | leitura |
| e27236 | Legislação de Trânsito | alternativa A, B, D e explicação |  | leitura |
| e27255 | Legislação de Trânsito | alternativa B, C, D, E e explicação |  | leitura |
| e27257 | Legislação de Trânsito | alternativa A, B, C, D e explicação |  | leitura |
| e27261 | Legislação de Trânsito | alternativa B, C, D, E e explicação |  | leitura |
| e18696 | Legislação de Trânsito | só explicação | CTB, art. 181, XIV: estacionar nos viadutos, pontes e túneis é infração grave, com multa e remoção do veículo, haja ou não placa específica no local. | leitura |
| e20951 | Legislação de Trânsito | só explicação | CTB, art. 181, XVI: é infração grave estacionar em aclive ou declive sem o veículo estar devidamente freado e sem calço de segurança, quando se tratar de veículo com peso bruto total superior a 3.500 kg. | leitura |
| e20959 | Legislação de Trânsito | só explicação | Giroflex e sirene são privativos de veículos autorizados (CTB, art. 29, VII e VIII). Conduzir veículo com equipamento ou acessório proibido ou com o sistema de iluminação e sinalização alterado é infração grave (art. 230, XII e XIII). | leitura |
| e22071 | Legislação de Trânsito | só explicação | CTB, art. 252, III: dirigir com incapacidade física ou mental temporária que comprometa a segurança do trânsito é infração média, punida com multa. | leitura |
| e16439 | Legislação de Trânsito | só explicação | CTB, art. 302, § 1º: a pena aumenta de um terço à metade se o agente não tem habilitação, pratica o crime em faixa de pedestres ou na calçada, deixa de prestar socorro ou, no exercício da profissão, conduz veículo de transporte de passageiros. A influência de álcool qualifica o crime (§ 3º). | leitura |
| e13991 | Legislação de Trânsito | alternativa A e explicação | O homicídio culposo na direção de veículo tem tipo próprio no art. 302 do CTB, com detenção de dois a quatro anos e suspensão ou proibição de se obter a habilitação. Há causas de aumento (§ 1º), como não ser habilitado, e forma qualificada pela influência de álcool (§ 3º). | leitura |
| e23126 | Legislação de Trânsito | só explicação | CTB, art. 244, III e § 1º: fazer malabarismo ou equilibrar-se em uma roda é infração também para os ciclos. Não é conduta livre, não se limita à calçada e não é crime. | leitura |
| e18701 | Legislação de Trânsito | só explicação | CTB, arts. 30 e 198: quem percebe que será ultrapassado deve facilitar a manobra, e deixar de dar passagem pela esquerda quando solicitado é infração média. | leitura |
| e17554 | Legislação de Trânsito | só explicação | CTB, art. 123, § 1º: o novo proprietário tem trinta dias para providenciar o novo certificado de registro. Vencido esse prazo sem a transferência, o antigo proprietário deve encaminhar o comprovante da venda em 60 dias (art. 134), sob pena de responder solidariamente pelas penalidades. | leitura |
| e20967 | Legislação de Trânsito | só explicação | CTB, art. 302, § 1º: aumentam a pena de um terço à metade a falta de habilitação, o crime em faixa de pedestres ou calçada, a omissão de socorro e a condução de veículo de transporte de passageiros no exercício da profissão. | leitura |
| e13990 | Legislação de Trânsito | só explicação | CTB, art. 306, § 1º, I: 6 decigramas de álcool por litro de sangue ou 0,3 miligrama por litro de ar alveolar. A alteração da capacidade psicomotora também pode ser provada por sinais. | leitura |
| e16440 | Legislação de Trânsito | só explicação | A infração do art. 165 não exige concentração mínima (há só a margem de erro do aparelho). O crime do art. 306 exige 6 dg/L de sangue ou 0,3 mg/L de ar alveolar, ou sinais de alteração da capacidade psicomotora. | leitura |
| e27209 | Legislação de Trânsito | só explicação | CTB, art. 256: são penalidades a advertência por escrito, a multa, a suspensão do direito de dirigir, a cassação da CNH e da Permissão para Dirigir e a frequência obrigatória em curso de reciclagem. Prisão administrativa não é penalidade de trânsito. | leitura |
| e20971 | Legislação de Trânsito | só explicação | Resolução CONTRAN nº 996/2023: a bicicleta elétrica tem motor auxiliar que só funciona com o pedalamento, sem acelerador, com velocidade máxima de assistência de 32 km/h. | leitura |
| e13707 | Direito Processual Penal Militar | alternativa A, D e explicação | CF, art. 125, § 4º: a Justiça Militar estadual julga os militares dos Estados nos crimes militares e as ações contra atos disciplinares, ressalvada a competência do júri quando a vítima for civil. Civil não é julgado pela Justiça Militar estadual. | leitura |
| e17197 | Direito Processual Penal Militar | só explicação | CPPM, art. 88: a competência é, de regra, determinada pelo lugar da infração, com regras subsidiárias. Domicílio do acusado e residência da vítima não são o critério geral. | leitura |
| e13705 | Direito Processual Penal Militar | só explicação | O art. 79 do CPPM fixa a denúncia em 5 dias (acusado preso) e 15 dias (solto), contados do recebimento dos autos pelo Ministério Público Militar para esse fim. | leitura |
| e13719 | Direito Processual Penal Militar | só explicação | O CPPM prevê apelação das sentenças definitivas de condenação ou absolvição (art. 526), no prazo de cinco dias (art. 529), dirigida ao STM no âmbito da Justiça Militar da União. | leitura |
| e14129 | Direito Processual Penal Militar | só explicação | Segundo o STM, a menagem é espécie de prisão cautelar e, salvo quando concedida em residência ou cidade, computa-se na pena. Distratores: a menagem cabe em crimes com pena máxima de até quatro anos, e o MP opina em três dias (CPPM, arts. 263 e 264, § 1º); o insubmisso tem o quartel por menagem independentemente de decisão judicial (art. 266); a periculosidade fundamenta a preventiva (art. 255). | leitura |
| e14131 | Direito Processual Penal Militar | só explicação | Correta: o CPPM autoriza que particular prenda o foragido. Distratores: o sursis não se confunde com o indulto; o livramento pode ser requerido pelo sentenciado, cônjuge ou parente em linha reta, não colateral (art. 619); exige metade da pena se primário e dois terços se reincidente (art. 618); os incidentes de execução são decididos pelo juiz auditor ou pelo presidente do STM. | leitura |
| e14768 | Direito Processual Penal Militar | alternativa A e explicação | O Conselho Especial é formado para o processo de oficial e se dissolve ao final. O Permanente atua por período determinado e julga as praças. Após a Lei nº 13.774/2018, o civil é julgado singularmente pelo juiz federal da Justiça Militar. | leitura |
| e14767 | Direito Processual Penal Militar | só explicação | O Conselho é formado pelo juiz togado e por quatro juízes militares. O Especial julga oficiais e o Permanente, praças. Após a Lei nº 13.774/2018, civis são julgados singularmente pelo juiz federal da Justiça Militar. | leitura |
| e14118 | Direito Processual Penal Militar | só explicação | A praça denunciada por crime militar responde perante o Conselho Permanente de Justiça. O Conselho Especial julga oficiais, e os civis são julgados singularmente pelo juiz federal (Lei nº 13.774/2018). | leitura |
| e18329 | Direito Processual Penal Militar | alternativa E e explicação |  | leitura |
| e18330 | Direito Processual Penal Militar | alternativa D e explicação |  | leitura |
| e18331 | Direito Processual Penal Militar | alternativa E e explicação |  | leitura |
| e18332 | Direito Processual Penal Militar | alternativa E e explicação |  | leitura |
| e18333 | Direito Processual Penal Militar | alternativa E e explicação |  | leitura |
| e18334 | Direito Processual Penal Militar | alternativa E e explicação |  | leitura |
| e18335 | Direito Processual Penal Militar | alternativa D e explicação |  | leitura |
| e18336 | Direito Processual Penal Militar | alternativa E e explicação |  | leitura |
| e18337 | Direito Processual Penal Militar | alternativa E e explicação |  | leitura |
| e18338 | Direito Processual Penal Militar | alternativa E e explicação |  | leitura |
| e18339 | Direito Processual Penal Militar | alternativa E e explicação |  | leitura |
| e18341 | Direito Processual Penal Militar | alternativa E e explicação |  | leitura |
| e18342 | Direito Processual Penal Militar | alternativa E e explicação |  | leitura |
| e18343 | Direito Processual Penal Militar | alternativa E e explicação |  | leitura |
| e18344 | Direito Processual Penal Militar | alternativa E e explicação |  | leitura |
| e18345 | Direito Processual Penal Militar | alternativa D e explicação |  | leitura |
| e18346 | Direito Processual Penal Militar | alternativa E e explicação |  | leitura |
| e18347 | Direito Processual Penal Militar | alternativa E e explicação |  | leitura |
| e18348 | Direito Processual Penal Militar | alternativa E e explicação |  | leitura |
| e29751 | Direitos Humanos | alternativa D e explicação | A Lei nº 10.559/2002 criou a Comissão de Anistia (art. 12), que examina os requerimentos e assessora o Ministro de Estado na decisão. Criada no âmbito do Ministério da Justiça, ela passou depois à pasta de Direitos Humanos (Lei nº 13.844/2019). A Corte IDH, a CNV, a PGR e o Congresso não julgam esses requerimentos. | leitura |
| e29646 | Direitos Humanos | alternativa C e explicação |  | leitura |
| e26470 | Direitos Humanos | alternativa A, B, D, E e explicação |  | leitura |
| e23991 | Legislação de Trânsito | alternativa C e explicação |  | leitura |
| e24008 | Legislação de Trânsito | alternativa A e explicação |  | leitura |
| e14777 | Direito Processual Penal Militar | alternativa A e explicação |  | leitura |
| e13720 | Direito Processual Penal Militar | alternativa B e explicação |  | leitura |
| e13713 | Direito Processual Penal Militar | alternativa A, D e explicação |  | leitura |
| e14757 | Direito Processual Penal Militar | alternativa A e explicação |  | leitura |
| e13703 | Direito Processual Penal Militar | alternativa A e explicação |  | leitura |
| e13699 | Direito Processual Penal Militar | alternativa A e explicação |  | leitura |
| e13700 | Direito Processual Penal Militar | alternativa C e explicação |  | leitura |
| e13701 | Direito Processual Penal Militar | alternativa D e explicação |  | leitura |
| e13709 | Direito Processual Penal Militar | alternativa B, D e explicação |  | leitura |
| e13711 | Direito Processual Penal Militar | alternativa A, C e explicação |  | leitura |
| e13717 | Direito Processual Penal Militar | alternativa A, D e explicação |  | leitura |
| e14783 | Direito Processual Penal Militar | alternativa A e explicação |  | leitura |
| e14789 | Direito Processual Penal Militar | alternativa B e explicação |  | leitura |
| e14770 | Direito Processual Penal Militar | alternativa D e explicação |  | leitura |
| e13708 | Direito Processual Penal Militar | alternativa B e explicação |  | leitura |
| e19939 | Medicina Legal | alternativa B, E e explicação |  | leitura |
| e21059 | Medicina Legal | alternativa C e explicação |  | leitura |
| e19953 | Medicina Legal | alternativa A, C e explicação |  | leitura |
| e19955 | Medicina Legal | alternativa A, D e explicação |  | leitura |
| e19954 | Medicina Legal | alternativa D e explicação |  | leitura |
| e19949 | Medicina Legal | alternativa A, B e explicação |  | leitura |
| e19948 | Medicina Legal | alternativa A, B e explicação |  | leitura |
| e19966 | Medicina Legal | alternativa B, C e explicação |  | leitura |
| e19965 | Medicina Legal | alternativa C e explicação |  | leitura |
| e19947 | Medicina Legal | alternativa A, C e explicação |  | leitura |
| e21053 | Medicina Legal | alternativa A e explicação |  | leitura |
| e14046 | Medicina Legal | alternativa D e explicação |  | leitura |
| e15345 | Medicina Legal | alternativa B e explicação |  | leitura |
| e14048 | Medicina Legal | alternativa B e explicação |  | leitura |
| e21061 | Medicina Legal | alternativa B e explicação |  | leitura |
| e21058 | Medicina Legal | alternativa E e explicação |  | leitura |
| e19968 | Medicina Legal | alternativa B, D e explicação |  | leitura |
| e14044 | Medicina Legal | alternativa A, B e explicação |  | leitura |
| e14045 | Medicina Legal | alternativa C, D e explicação |  | leitura |
| e15329 | Medicina Legal | alternativa A e explicação |  | leitura |
| e15319 | Medicina Legal | alternativa A e explicação |  | leitura |
| e19956 | Medicina Legal | alternativa B, C e explicação |  | leitura |
| e24095 | Medicina Legal | alternativa D e explicação |  | leitura |
| e24093 | Medicina Legal | alternativa B e explicação |  | leitura |
| e24085 | Medicina Legal | alternativa B e explicação |  | leitura |
| e19936 | Medicina Legal | alternativa A, B e explicação |  | leitura |
| e24072 | Medicina Legal | alternativa C e explicação |  | leitura |
| e14348 | Criminalística | alternativa D e explicação |  | leitura |
| e13496 | Criminalística | alternativa D, E e explicação |  | leitura |
| e14303 | Criminalística | alternativa D e explicação |  | leitura |
| e14346 | Criminalística | alternativa A e explicação |  | leitura |
| e13492 | Criminalística | alternativa C, E e explicação |  | leitura |
| e13474 | Criminalística | alternativa A e explicação |  | leitura |
| e13475 | Criminalística | alternativa C, E e explicação |  | leitura |
| e13488 | Criminalística | alternativa B, C e explicação |  | leitura |
| e14345 | Criminalística | alternativa A e explicação |  | leitura |
| e13482 | Criminalística | alternativa A, B e explicação |  | leitura |
| e13478 | Criminalística | alternativa A e explicação |  | leitura |
| e22355 | Criminalística | alternativa C e explicação |  | leitura |
| e23458 | Criminalística | alternativa E e explicação |  | leitura |
| e22349 | Criminalística | alternativa A e explicação |  | leitura |
| e22385 | Criminalística | alternativa A e explicação |  | leitura |
| e22389 | Criminalística | alternativa E e explicação |  | leitura |
| e14321 | Criminalística | alternativa C e explicação |  | leitura |
| e22384 | Criminalística | alternativa E e explicação |  | leitura |
| e22383 | Criminalística | alternativa A e explicação |  | leitura |
| e13498 | Criminalística | alternativa A e explicação |  | leitura |
| e29273 | Medicina Legal | só explicação | O art. 121-A, § 1º, do CP (Lei nº 14.994/2024) define as razões da condição do sexo feminino: violência doméstica e familiar, ou menosprezo ou discriminação à condição de mulher. Não basta que a vítima seja mulher, e o laudo de necropsia contribui para a análise do contexto. | leitura |
| e29712 | Direitos Humanos | só explicação | O art. 7º da Lei Maria da Penha lista, entre outras, as violências física, psicológica, sexual, patrimonial e moral, e desde a Lei nº 15.384/2026 também a violência vicária (inciso VI), praticada contra filhos, parentes ou pessoas próximas para atingir a mulher. O rol não se restringe às formas que deixam vestígios nem às praticadas por estranhos. | leitura |
| e29211 | Medicina Legal | só explicação | O art. 7º da Lei Maria da Penha enumera, entre outras, as violências física, psicológica, sexual, patrimonial, moral e, desde a Lei nº 15.384/2026, vicária. O laudo médico-legal registra sobretudo a violência física e a sexual, mas as outras formas também geram medidas protetivas. | leitura |
| e15331 | Medicina Legal | só explicação | O exame criminológico é avaliação multidisciplinar de prognóstico, e o juiz decide de forma fundamentada, sem ficar vinculado a ele. Atenção: desde a Lei nº 14.843/2024, o art. 112, § 1º, da LEP exige o exame para a progressão de regime. | leitura |
| e15330 | Medicina Legal | só explicação | A medida de segurança (internação ou tratamento ambulatorial) se funda na periculosidade, verificada por perícia periódica. Pelo art. 97, § 1º, do CP, o prazo é indeterminado até cessar a periculosidade, mas a Súmula 527 do STJ limita a duração ao máximo da pena cominada ao delito. | leitura |
| e29208 | Medicina Legal | só explicação | O art. 97 do CP prevê a internação se o fato é punível com reclusão e permite o tratamento ambulatorial se é punível com detenção. O prazo mínimo é de um a três anos e a medida dura até cessar a periculosidade, observado o teto da Súmula 527 do STJ (máximo da pena cominada). | leitura |

## A desativar (`backend/revisoes/desativar-jur-penal.json`)

| id | matéria | motivo |
|---|---|---|
| e17205 | Direito Processual Penal Militar | gabarito errado: a alternativa marcada (E, "apenas em 5 dias da sentença condenatória") é falsa; a revisão criminal cabe a qualquer tempo (CPPM art. 550 e ss.; alternativa A) |
| e20616 | Direito Processual Penal Militar | gabarito errado: a alternativa marcada (STF) não tem base na CF art. 102, I, d; o mandado de segurança contra atos do STM é julgado pelo próprio STM (Lei 8.457/1992, art. 6º, I, d; alternativa C) |
| e16436 | Legislação de Trânsito | CTB art. 307 só alcança a violação de suspensão ou proibição; dirigir com habilitação cassada é o art. 309 (exige perigo de dano). Enunciado junta os dois casos e a alternativa marcada fica errada. |
| e22054 | Legislação de Trânsito | A conduta descrita não corresponde ao CTB art. 222 (que trata de iluminação de veículos de emergência); o antigo art. 250, II, foi revogado. Sem base legal para o gabarito. |
| e22068 | Legislação de Trânsito | Gabarito errado: ciclomotor sem capacete é o art. 244, I (gravíssima, com suspensão), alternativa D; a marcada (B, grave, art. 248) está errada. |
| e24109 | Medicina Legal | Gabarito errado: o art. 158-A do CPP define a cadeia de custódia como na alternativa B; a marcada (E, sigilo da identidade do perito) é falsa. |
| e27217 | Legislação de Trânsito | Redação anterior à Lei 14.071/2020: capacete sem viseira ou óculos é hoje o art. 244, X (infração média), e sem capacete é o art. 244, I (gravíssima). O enunciado admite B e E. |
| e15959 | Direito Penal Militar | a pergunta trata da reforma como pena principal do CPM, revogada pela Lei nº 14.688/2023 (art. 55, g) |
| e22720 | Direito Penal Militar | a pergunta trata da pena de suspensão do exercício do posto, revogada pela Lei nº 14.688/2023 (art. 55, f) |
| e22721 | Direito Penal Militar | a pergunta trata da reforma como pena principal do CPM, revogada pela Lei nº 14.688/2023 (art. 55, g) |
| e14104 | Direito Penal Militar | prova de 2022 superada: o art. 174 do CPM passou a cominar detenção de um a dois anos (e a pena de suspensão do posto foi revogada) pela Lei nº 14.688/2023 |
| e27099 | Direito Penal Militar | o enunciado atribui ao CPM o crime genérico de omissão de socorro, que ele não tem: o art. 201 só trata do comandante que não socorre navio ou aeronave |
| e20172 | Criminalística | o enunciado pergunta sobre pelo sem raiz e as alternativas são sobre tafonomia: nenhuma responde |
| e17155 | Direito Penal Militar | pergunta a sabotagem como crime militar: o CPM não tem esse tipo, e o do CP art. 359-R exige o fim de abolir o Estado Democrático de Direito, que a alternativa marcada não traz |
| e26472 | Legislação Penal Especial | o gabarito manda lavrar termo circunstanciado para porte de maconha para uso próprio; pelo STF (Tema 506, item 3) a polícia apreende a droga e notifica o autor para comparecer em juízo, sem efeitos penais; nenhuma alternativa traz isso |
| e30308 | Legislação Penal Especial | superada: o STJ revisou a Súmula 630 (Tema 1.194, set/2025); quem admite a posse para uso próprio e nega o tráfico tem a atenuante, em proporção menor |
| e30309 | Legislação Penal Especial | a Súmula 528 do STJ foi cancelada em 23/02/2022; hoje a competência é do juízo federal do destino da droga |
| e16448 | Legislação de Trânsito | CTB, art. 181, XVII (redação da Lei nº 13.146/2015): estacionar em desacordo com a regulamentação da placa é infração grave; a marcada diz média e nenhuma alternativa diz grave |
| e23995 | Legislação de Trânsito | CTB, art. 181, VIII: estacionar sobre canteiro central é infração grave (alternativa A); a marcada (B) diz gravíssima, contra a própria explicação |
| e16425 | Legislação de Trânsito | CTB, art. 285 (redação da Lei nº 14.229/2021): o recurso tem efeito suspensivo; a marcada afirma que não tem |
| e19453 | Direito Processual Penal Militar | LC nº 75/1993, art. 121: o Procurador-Geral de Justiça Militar é nomeado pelo Procurador-Geral da República (alternativa E); a marcada (C) diz Presidente da República |
| e21684 | Direito Processual Penal Militar | CPP, art. 324, II: não cabe fiança em caso de prisão militar, e o CPPM não prevê fiança; a premissa e a alternativa marcada não se sustentam |
| e21728 | Direito Processual Penal Militar | STF, Tema 1.200 (ARE 1320744): a perda da graduação da praça pode ser declarada como efeito secundário da condenação; a marcada exige processo específico |
| e25521 | Medicina Legal | norma superada: LEP art. 9º-A (Lei 15.295/2025) exige coleta do condenado a reclusão em regime inicial fechado; a marcada traz o critério anterior |
| e29215 | Medicina Legal | premissa superada: LEP art. 9º-A (Lei 15.295/2025) não alcança todo condenado por crime violento ou hediondo, e sim o de reclusão em regime inicial fechado |
| e29719 | Direitos Humanos | premissa superada: feminicídio é crime autônomo (CP art. 121-A, Lei 14.994/2024), não qualificadora |
| e30220 | Legislação Penal Especial | premissa superada: LEP art. 9º-A (Lei 15.295/2025) impõe a coleta ao condenado a reclusão em regime inicial fechado, não pela natureza do crime |

## O que a revisão não consegue corrigir

O arquivo de revisão não altera `fundamento` nem enunciado.

- **Fundamento que continua citando artigo errado:** e16437 (CTB 311; é CP 311), e18705 (CTB 199), e19852 (244, IV, revogado), e22039 (182, VI; é XI), e22043 (188; é 193), e22059 (230, X; é XVIII), e22060 (230, XX; é 180), e22073 (251; é 247), e21632 (CTB 306; é CPM 279), e21663 (CP 157; é CPM 242), e21675 (CP 269; é CPM 297), e19408, e19420, e17159, e17154 (citam o CPM, que não tem o tipo).
- **Enunciado com premissa desatualizada (gabarito segue identificável):** e29711 (cita a Lei 12.990, revogada), e30220 (perfil genético pelo critério antigo), e27218 (criança menor de sete anos). A explicação de e29711, e30220 e e27218 já informa a regra vigente.
- **Imprecisão mantida:** e14346 e e19954 dizem que o assistente técnico acompanha o exame; pelo CPP, art. 159, § 4º, ele atua após a admissão pelo juiz e a conclusão dos exames.
- **Não verificado, mantido:** e20622 (efeito dos embargos de declaração sobre o prazo no STM), e14749 (enunciado amplia o tipo do art. 151 do CPM), e21669 (o CPM tem tipo próprio no art. 333, restrito a repartição ou estabelecimento militar), e23116 (placa azul é do modelo antigo).
