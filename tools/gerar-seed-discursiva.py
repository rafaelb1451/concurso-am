import json, math, os, sys

# Gera backend/src/main/resources/seed-discursiva.json. Uso: python3 tools/gerar-seed-discursiva.py [destino]

CPL = 90
def linhas(t):
    n = 0
    for p in t.replace("\r\n", "\n").split("\n"):
        p = p.strip()
        if p:
            n += math.ceil(len(p) / CPL)
    return n

def crit_red(dominio, argum):
    return [
        {"nome": "Domínio do tema e desenvolvimento do conteúdo", "pontosMax": 7, "descricao": dominio},
        {"nome": "Argumentação e posicionamento", "pontosMax": 4, "descricao": argum},
        {"nome": "Estrutura textual e coesão", "pontosMax": 4,
         "descricao": "Texto dissertativo com introdução que apresenta o tema, desenvolvimento em parágrafos encadeados e conclusão que retoma a tese; uso adequado de conectivos e de referenciação, sem repetições nem saltos de ideia."},
        {"nome": "Expressão e gramática", "pontosMax": 3,
         "descricao": "Registro formal, clareza, precisão vocabular, concordância, regência, pontuação e ortografia conforme a norma-padrão."},
        {"nome": "Respeito ao limite de linhas e ao gênero", "pontosMax": 2,
         "descricao": "Texto com no máximo 20 linhas, sem título obrigatório e sem identificação do autor; o que passa do limite não é considerado na correção. Pontue 2 se respeitou o limite e o gênero dissertativo, 1 se houve falha parcial e 0 se ultrapassou o limite de forma relevante ou não é dissertativo."},
    ]

def crit_sit(problema, norma, solucao):
    return [
        {"nome": "Identificação do problema e domínio do conteúdo", "pontosMax": 6, "descricao": problema},
        {"nome": "Fundamentação normativa e técnica", "pontosMax": 4, "descricao": norma},
        {"nome": "Providências ou solução proposta", "pontosMax": 4, "descricao": solucao},
        {"nome": "Estrutura textual e coesão", "pontosMax": 2,
         "descricao": "Resposta organizada (diagnóstico, fundamento e providências), com parágrafos encadeados e conclusão objetiva."},
        {"nome": "Expressão e gramática", "pontosMax": 2,
         "descricao": "Registro formal, clareza, precisão vocabular e correção gramatical conforme a norma-padrão."},
        {"nome": "Respeito ao limite de linhas", "pontosMax": 2,
         "descricao": "Resposta com no máximo 20 linhas; o que passa do limite não é considerado. Pontue 2 se respeitou, 1 se houve falha parcial e 0 se ultrapassou de forma relevante."},
    ]

LEG = "Fundamento conferido nos textos compilados em docs/legislacao. "
T = []

# ---------------- REDAÇÕES ----------------
T.append({
 "codigo": "anpd-redacao-dados-administracao-publica",
 "certame": "ANPD", "tipo": "REDACAO", "formacao": None,
 "materia": "Redação", "assunto": "Proteção de dados pessoais e administração pública",
 "titulo": "Transparência e privacidade: dados pessoais na administração pública",
 "enunciado": "O Estado coleta e trata grandes volumes de dados pessoais para executar políticas públicas e, ao mesmo tempo, deve prestar contas à sociedade. Redija um texto dissertativo, de até 20 linhas, sobre a proteção de dados pessoais na administração pública. Em seu texto, aborde, necessariamente: (1) a finalidade pública e o interesse público como fundamento do tratamento; (2) a convivência entre transparência e privacidade; (3) o papel da governança e da autoridade nacional de proteção de dados.",
 "limiteLinhas": 20, "pontuacaoMaxima": 20,
 "respostaModelo": "O Estado só consegue prestar serviços públicos quando conhece seus cidadãos, o que o leva a tratar grande volume de dados pessoais. Esse poder, porém, não é ilimitado: a Lei Geral de Proteção de Dados admite o tratamento pelo poder público para atender à sua finalidade pública e executar competências legais, desde que o cidadão seja informado, de forma clara e acessível, sobre a previsão legal, a finalidade e os procedimentos adotados.\nÉ nesse ponto que transparência e privacidade se encontram. Longe de se excluírem, ambas decorrem do mesmo dever de prestar contas: a administração deve mostrar o que faz com os dados, mas não precisa expor a vida íntima de quem os forneceu. Divulgar a lista de beneficiários de um programa social com CPF e endereço, por exemplo, atende mal ao princípio da necessidade e pode causar dano ao titular.\nPor isso, a boa gestão depende de governança: indicação de encarregado, registro das operações, medidas de segurança e relatórios de impacto quando o risco for alto. A autoridade nacional, por sua vez, orienta, fiscaliza e pode determinar providências aos órgãos públicos.\nConclui-se que proteger dados pessoais é condição para a confiança no Estado. Cabe à administração tratar apenas o necessário, ser transparente sobre isso e prestar contas, sob a fiscalização da ANPD.",
 "errosComuns": [
  "Dizer que a LGPD impede o Estado de tratar dados: a lei prevê o tratamento pelo poder público, para finalidade pública e com informação ao titular.",
  "Tratar transparência e privacidade como valores que se anulam, em vez de mostrar como se conciliam (publicar o necessário, proteger o dado pessoal).",
  "Esquecer a autoridade nacional e a governança (encarregado, segurança, relatório de impacto).",
  "Listar leis e artigos sem argumento próprio, ou citar número de artigo de que não tem certeza.",
  "Introdução genérica (\"desde os primórdios...\") que gasta linhas sem apresentar o tema.",
  "Passar de 20 linhas ou escrever título e assinatura."],
 "fundamento": LEG + "Lei 13.709/2018 (LGPD): art. 1º (objeto); art. 2º (fundamentos); art. 6º, I, III, VII e X (finalidade, necessidade, segurança, responsabilização e prestação de contas); art. 23 (tratamento pelo poder público para atender à finalidade pública, com informação clara ao titular e encarregado); art. 38 (relatório de impacto); art. 41 (encarregado); art. 55-J (competências da ANPD).",
 "criterios": crit_red(
   "Explica que o poder público pode e deve tratar dados para finalidade pública (art. 23 da LGPD), com informação clara ao titular, e indica ao menos dois princípios do art. 6º (finalidade, necessidade, segurança, prestação de contas). Contempla os três aspectos pedidos no enunciado.",
   "Defende uma tese própria sobre a conciliação entre transparência e privacidade, com exemplo concreto (ex.: divulgação de lista com dado pessoal desnecessário) e conclusão que decorre do que foi argumentado."),
 "ordem": 1})

T.append({
 "codigo": "anpd-redacao-regulacao-participacao",
 "certame": "ANPD", "tipo": "REDACAO", "formacao": None,
 "materia": "Redação", "assunto": "Regulação e agências reguladoras",
 "titulo": "Regulação com autonomia, participação social e qualidade normativa",
 "enunciado": "As agências reguladoras exercem função técnica de grande impacto sobre mercados e direitos, o que exige autonomia, mas também controle e legitimidade. Redija um texto dissertativo, de até 20 linhas, sobre a atuação regulatória do Estado brasileiro. Em seu texto, aborde, necessariamente: (1) a autonomia das agências e a necessidade de prestação de contas; (2) a participação da sociedade na produção de normas; (3) a importância de avaliar os impactos das normas antes de editá-las.",
 "limiteLinhas": 20, "pontuacaoMaxima": 20,
 "respostaModelo": "A regulação é a forma pela qual o Estado corrige falhas de mercado e protege direitos sem executar diretamente toda atividade econômica. Para que seja técnica e estável, as agências reguladoras recebem natureza especial, caracterizada pela ausência de subordinação hierárquica e por autonomia funcional, decisória, administrativa e financeira. Autonomia, contudo, não significa ausência de controle.\nA legitimidade da decisão regulatória vem, sobretudo, de como ela é produzida. A participação social, por meio de consultas e audiências públicas, permite que consumidores, empresas e especialistas apontem custos e riscos que o regulador não enxergaria sozinho. Decisões colegiadas, reuniões públicas e a divulgação dos relatórios de participação tornam o processo verificável.\nO mesmo vale para a análise de impacto regulatório, que obriga a agência a demonstrar o problema, comparar alternativas e estimar efeitos antes de editar a norma. Com isso, evita-se a regulação baseada em intuição e a imposição de obrigações maiores que o necessário ao interesse público.\nPortanto, agências fortes são aquelas que combinam independência técnica com transparência, participação e avaliação de resultados, o que fortalece a segurança jurídica e a confiança da sociedade.",
 "errosComuns": [
  "Confundir autonomia com ausência de controle: a lei prevê controle externo, relatório anual, ouvidoria e processo decisório colegiado.",
  "Falar de \"regulação\" apenas como fiscalização e punição, esquecendo a função normativa e a participação social.",
  "Citar a AIR sem explicar para que serve (comparar alternativas e estimar impactos antes da norma).",
  "Tratar consulta pública como mera formalidade, sem dizer que alimenta a decisão.",
  "Afirmar prazos ou números sem certeza.",
  "Texto sem posicionamento: apenas descreve institutos."],
 "fundamento": LEG + "Lei 13.848/2019: art. 3º (natureza especial: ausência de tutela ou subordinação hierárquica, autonomia funcional, decisória, administrativa e financeira, investidura a termo dos dirigentes); art. 4º (adequação entre meios e fins); art. 6º (Análise de Impacto Regulatório); art. 7º (decisão colegiada); art. 9º (consulta pública prévia, duração mínima de 45 dias, salvo urgência motivada); art. 10 (audiência pública); art. 14 (controle externo pelo Congresso Nacional, com auxílio do TCU); art. 22 (ouvidor).",
 "criterios": crit_red(
   "Define a autonomia especial das agências (sem subordinação hierárquica; autonomia funcional, decisória, administrativa e financeira) e relaciona prestação de contas e controle. Trata dos três aspectos pedidos (autonomia e controle, participação social, avaliação de impacto).",
   "Sustenta com argumentos que a legitimidade da regulação depende do processo (consulta/audiência pública, decisão colegiada, AIR) e que a norma não pode exceder o necessário ao interesse público (art. 4º da Lei 13.848/2019)."),
 "ordem": 2})

T.append({
 "codigo": "anpd-redacao-transformacao-digital",
 "certame": "ANPD", "tipo": "REDACAO", "formacao": None,
 "materia": "Redação", "assunto": "Transformação digital e governo digital",
 "titulo": "Transformação digital do Estado com segurança e confiança",
 "enunciado": "A digitalização dos serviços públicos amplia o acesso do cidadão ao Estado, mas aumenta o volume de dados pessoais tratados e a exposição a incidentes. Redija um texto dissertativo, de até 20 linhas, sobre a transformação digital na administração pública. Em seu texto, aborde, necessariamente: (1) os ganhos de eficiência e de acesso; (2) o compartilhamento e a interoperabilidade de dados entre órgãos; (3) a segurança da informação e a confiança do cidadão.",
 "limiteLinhas": 20, "pontuacaoMaxima": 20,
 "respostaModelo": "A transformação digital permite que o cidadão solicite um benefício, emita um documento ou acompanhe um processo sem sair de casa. Ao reduzir filas, retrabalho e custos, ela melhora a eficiência e aproxima o Estado de quem mais precisa dele, inclusive de regiões distantes dos grandes centros. Esses ganhos, porém, dependem de a tecnologia chegar a todos, o que exige atenção à inclusão digital.\nO uso compartilhado de dados entre órgãos é um dos pilares desse modelo. Dados mantidos em formato interoperável e estruturado evitam que o cidadão apresente a mesma informação várias vezes. Esse compartilhamento, contudo, deve atender a finalidades específicas de políticas públicas e respeitar os princípios da proteção de dados, como finalidade, necessidade e transparência.\nNo centro de tudo está a segurança. Quanto mais serviços digitais, maior o risco de vazamentos e acessos indevidos. Cabe aos órgãos adotar medidas técnicas e administrativas de proteção, manter registro das operações, comunicar incidentes relevantes à autoridade nacional e aos titulares e adotar boas práticas de governança.\nAssim, a transformação digital só se sustenta se for acompanhada de confiança. Eficiência sem proteção de dados corrói a legitimidade do serviço público.",
 "errosComuns": [
  "Tratar a digitalização só como ganho de eficiência, ignorando riscos e inclusão digital.",
  "Dizer que compartilhar dados entre órgãos é livre: exige finalidade específica e respeito aos princípios da LGPD.",
  "Falar de segurança de forma vaga (\"proteger os dados\") sem indicar medidas ou deveres (registro, comunicação de incidente, governança).",
  "Misturar tecnologia (blockchain, IA etc.) sem relação com o tema, para \"enfeitar\" o texto.",
  "Conclusão que apenas repete a introdução."],
 "fundamento": LEG + "Lei 13.709/2018 (LGPD): art. 6º, I, III, VII e VIII (finalidade, necessidade, segurança e prevenção); art. 25 (dados em formato interoperável e estruturado para uso compartilhado, execução de políticas públicas e prestação de serviços públicos); art. 26 (uso compartilhado de dados pelo Poder Público para finalidades específicas, respeitados os princípios do art. 6º); art. 37 (registro das operações); art. 46 (medidas de segurança); art. 48 (comunicação de incidente à autoridade nacional e ao titular); art. 50 (boas práticas e governança).",
 "criterios": crit_red(
   "Apresenta ganhos de eficiência e de acesso e trata do compartilhamento/interoperabilidade (arts. 25 e 26 da LGPD) e da segurança (arts. 46 e 48), cobrindo os três aspectos do enunciado.",
   "Constrói a tese de que eficiência e proteção de dados são complementares, com exemplos de serviço público digital e de medidas de governança, e conclui com proposta ou síntese coerente."),
 "ordem": 3})

T.append({
 "codigo": "anpd-redacao-criancas-ambiente-digital",
 "certame": "ANPD", "tipo": "REDACAO", "formacao": None,
 "materia": "Redação", "assunto": "Proteção de crianças e adolescentes no ambiente digital",
 "titulo": "Proteção integral de crianças e adolescentes no ambiente digital",
 "enunciado": "Crianças e adolescentes passam parte crescente da vida em jogos, redes sociais e aplicativos que coletam seus dados e influenciam seu comportamento. Redija um texto dissertativo, de até 20 linhas, sobre a proteção de crianças e adolescentes no ambiente digital. Em seu texto, aborde, necessariamente: (1) o princípio do melhor interesse e a proteção de dados dessas pessoas; (2) as responsabilidades de fornecedores, de famílias e do poder público; (3) o papel da fiscalização e da educação digital.",
 "limiteLinhas": 20, "pontuacaoMaxima": 20,
 "respostaModelo": "O ambiente digital é, para crianças e adolescentes, espaço de aprendizado e de lazer, mas também de exposição a riscos como assédio, conteúdo impróprio e exploração comercial dos seus dados. Por serem pessoas em desenvolvimento, devem receber proteção prioritária, tendo como parâmetro o seu melhor interesse, conforme a legislação de proteção de dados e o Estatuto Digital da Criança e do Adolescente.\nEssa proteção começa na concepção dos produtos. Fornecedores de serviços de acesso provável por menores devem adotar, por padrão, as configurações mais protetivas de privacidade, oferecer ferramentas de supervisão parental e abster-se de perfilar crianças e adolescentes para direcionar publicidade comercial. No caso de crianças, a LGPD exige consentimento específico e em destaque de um dos pais ou responsável.\nA responsabilidade é compartilhada. Às famílias cabe o cuidado ativo e contínuo, mas elas não podem ser o único filtro: sem informação clara e ferramentas simples, a supervisão é inviável. Ao poder público compete fiscalizar, orientar e promover a educação digital.\nProteger crianças on-line é, portanto, dever de toda a cadeia digital, e a fiscalização eficaz, aliada à educação, é o que torna a norma efetiva.",
 "errosComuns": [
  "Atribuir a proteção apenas às famílias, ignorando o dever dos fornecedores e do Estado.",
  "Defender vigilância massiva ou proibição genérica da internet: a lei veda mecanismos de vigilância massiva e privilegia proteção proporcional.",
  "Confundir criança e adolescente na regra de consentimento: o consentimento de pelo menos um dos pais vale para crianças (art. 14, § 1º, LGPD).",
  "Citar apenas o ECA físico, sem mencionar a LGPD e a lei específica do ambiente digital.",
  "Não relacionar o melhor interesse a medidas concretas (privacidade por padrão, supervisão parental, vedação de perfilamento para publicidade).",
  "Afirmar data de vigência ou sanção sem ter certeza."],
 "fundamento": LEG + "Lei 13.709/2018 (LGPD): art. 14, caput e §§ 1º, 2º e 4º (melhor interesse; consentimento específico e em destaque de ao menos um dos pais; informação pública; vedação de condicionar a participação em jogos e aplicações ao fornecimento de dados além do estritamente necessário). Lei 15.211/2025 (Estatuto Digital da Criança e do Adolescente): art. 3º (proteção prioritária e melhor interesse; parágrafo único sobre o acompanhamento pelos responsáveis); art. 7º (configuração mais protetiva por padrão); art. 17 (supervisão parental); art. 26 (vedado perfilamento comportamental para direcionar publicidade comercial); art. 34 (fiscalização por autoridade administrativa autônoma, vedada a vigilância massiva). Vigência a partir de 17/03/2026 (art. 41-A, incluído pela Lei 15.352/2026).",
 "criterios": crit_red(
   "Indica o melhor interesse como parâmetro (art. 14 da LGPD; art. 3º da Lei 15.211/2025), cita ao menos duas medidas concretas (privacidade por padrão, supervisão parental, vedação de perfilamento para publicidade, consentimento dos pais) e cobre os três aspectos pedidos.",
   "Argumenta que a responsabilidade é compartilhada (fornecedores, famílias, poder público) e que a fiscalização deve ser proporcional, sem vigilância massiva, acompanhada de educação digital."),
 "ordem": 4})

T.append({
 "codigo": "anpd-redacao-etica-publica",
 "certame": "ANPD", "tipo": "REDACAO", "formacao": None,
 "materia": "Redação", "assunto": "Ética pública",
 "titulo": "Ética pública e confiança nas instituições",
 "enunciado": "A confiança da sociedade nas instituições depende da conduta de quem exerce função pública, especialmente quando o servidor tem acesso a informações sensíveis de cidadãos e de empresas. Redija um texto dissertativo, de até 20 linhas, sobre a ética no serviço público. Em seu texto, aborde, necessariamente: (1) os princípios que orientam a administração pública; (2) o dever de sigilo e o uso responsável de informações; (3) mecanismos de integridade e de controle social.",
 "limiteLinhas": 20, "pontuacaoMaxima": 20,
 "respostaModelo": "A ética pública é a exigência de que quem exerce função estatal atue em favor do interesse coletivo, e não de interesses pessoais. A Constituição Federal indica o caminho ao submeter a administração pública aos princípios da legalidade, da impessoalidade, da moralidade, da publicidade e da eficiência. Respeitá-los é o que diferencia o servidor do mero executor de tarefas.\nEssa exigência é maior quando o agente lida com informações sensíveis. Servidores de órgãos de fiscalização conhecem dados pessoais e segredos empresariais; usá-los para vantagem própria, vazá-los ou consultá-los sem necessidade viola a confiança que sustenta a instituição, além de gerar responsabilidade. O sigilo, porém, não pode servir de escudo para a omissão: a regra é a publicidade, e o segredo é a exceção justificada.\nPara que a ética não dependa só da boa vontade individual, são necessários mecanismos de integridade: códigos de conduta, tratamento de conflitos de interesse, canais de denúncia protegidos, trilhas de auditoria e prestação de contas. O controle social complementa esse sistema, ao permitir que a sociedade acompanhe e questione.\nAssim, ética pública combina valores, regras e controles, e é a base da legitimidade do Estado.",
 "errosComuns": [
  "Reduzir ética a \"honestidade\" individual, sem tratar de regras institucionais e controles.",
  "Citar os princípios da administração pública de forma incompleta ou trocá-los por outros sem base (conferir o art. 37, caput, da Constituição).",
  "Opor sigilo e publicidade como se fossem absolutos: a regra é a publicidade, e o sigilo exige justificativa legal.",
  "Moralismo e generalizações (\"todo político é corrupto\") em vez de argumentos.",
  "Não tratar de nenhum mecanismo concreto de integridade ou de controle social."],
 "fundamento": "Constituição Federal, art. 37, caput (princípios da legalidade, impessoalidade, moralidade, publicidade e eficiência; texto constitucional de conhecimento estável, não compilado em docs/legislacao). Lei 13.709/2018 (LGPD), conferida em docs/legislacao: art. 6º, X (responsabilização e prestação de contas); art. 46 (medidas de segurança); art. 50 (governança e boas práticas).",
 "criterios": crit_red(
   "Lista corretamente os princípios do art. 37, caput, da Constituição (legalidade, impessoalidade, moralidade, publicidade e eficiência), trata do dever de sigilo e do uso responsável de informações e menciona mecanismos de integridade e de controle social.",
   "Defende tese clara de que a ética depende de valores, regras e controles, com exemplos (conflito de interesses, canal de denúncia, auditoria, transparência), evitando moralismo e generalização."),
 "ordem": 5})

# ---------------- SITUAÇÕES-PROBLEMA ----------------
T.append({
 "codigo": "anpd-situacao-direito-divulgacao-indevida",
 "certame": "ANPD", "tipo": "SITUACAO_PROBLEMA", "formacao": "DIREITO",
 "materia": "Proteção de Dados Pessoais", "assunto": "Tratamento de dados pelo poder público e atuação da ANPD",
 "titulo": "Direito: lista de beneficiários publicada com dados pessoais e de saúde",
 "enunciado": "Uma prefeitura publicou em seu portal, em arquivo aberto, a lista de beneficiários de um programa de assistência com nome, CPF, endereço completo e a condição de saúde que justificou a concessão do benefício. Titulares reclamaram ao órgão, sem resposta, e então apresentaram petição à ANPD. Na qualidade de especialista em regulação de proteção de dados com formação em Direito, elabore texto, de até 20 linhas, que: (1) classifique os dados e aponte o regime jurídico aplicável ao tratamento pelo poder público; (2) indique os princípios e deveres que a prefeitura parece ter descumprido; (3) descreva as providências esperadas da prefeitura e a atuação da ANPD no caso.",
 "limiteLinhas": 20, "pontuacaoMaxima": 20,
 "respostaModelo": "Os dados divulgados são pessoais e, quanto à condição de saúde, sensíveis (LGPD, art. 5º, II), o que exige hipótese legal própria (art. 11). A prefeitura é controladora pessoa jurídica de direito público; seu tratamento deve atender à finalidade pública, informar ao cidadão base legal, finalidade e procedimentos e contar com encarregado (art. 23).\nA publicação indiscriminada parece violar os princípios da finalidade, da necessidade e da segurança (art. 6º, I, III e VII): a transparência do programa pode ser atendida sem CPF, endereço e dado de saúde. Há ainda possível falha em medidas de prevenção (art. 6º, VIII) e dano indenizável (art. 42).\nA prefeitura deve retirar imediatamente o arquivo, buscar a remoção de cópias em indexadores, avaliar o incidente e comunicar a ANPD e os titulares, com a descrição dos dados, dos riscos e das medidas adotadas (art. 48), além de responder às reclamações (art. 18) e republicar a lista apenas com os dados estritamente necessários.\nA ANPD, ao apreciar a petição após reclamação não solucionada (art. 55-J, V), pode requisitar informações, enviar informe com medidas para cessar a violação (art. 31) e, se for o caso, fiscalizar e aplicar sanções em processo com contraditório e ampla defesa (art. 55-J, IV).",
 "errosComuns": [
  "Não identificar o dado de saúde como sensível e, por isso, de tratamento mais restrito.",
  "Defender que a publicação é lícita \"porque é transparência\", sem aplicar a necessidade e a finalidade.",
  "Esquecer que o poder público também é agente de tratamento e responde pela LGPD (art. 23 e seguintes).",
  "Propor apenas punição, sem providências imediatas de contenção (retirar o arquivo) e de comunicação do incidente.",
  "Confundir as sanções do art. 52 com as medidas do art. 31 (informe com medidas cabíveis a órgão público) sem justificar.",
  "Citar artigos da LGPD sem certeza do número."],
 "fundamento": LEG + "Lei 13.709/2018 (LGPD): art. 5º, II (dado pessoal sensível); art. 6º, I, III, VII e VIII; art. 11 (tratamento de dados sensíveis); art. 18 (direitos do titular); art. 23 (poder público); art. 31 (informe com medidas cabíveis em infração por órgão público); art. 42 (reparação de dano); art. 48 (comunicação de incidente de segurança); art. 52 (sanções administrativas, após procedimento com ampla defesa); art. 55-J, IV e V (fiscalização e petições de titular).",
 "criterios": crit_sit(
   "Classifica os dados (pessoais e sensível, quanto à saúde), identifica o poder público como controlador sujeito ao art. 23 e reconhece o caso como incidente/tratamento irregular, atendendo aos três itens do enunciado.",
   "Aplica corretamente os princípios do art. 6º (finalidade, necessidade, segurança, prevenção), o art. 11 para dados sensíveis, o art. 48 (comunicação) e a competência da ANPD (art. 55-J, IV e V; art. 31), sem citar dispositivo inexistente.",
   "Propõe providências concretas e na ordem certa: contenção (retirar o arquivo), comunicação à ANPD e aos titulares, resposta aos titulares e republicação mínima; descreve a atuação proporcional da ANPD (informe, fiscalização, processo com contraditório)."),
 "ordem": 6})

T.append({
 "codigo": "anpd-situacao-ti-incidente-seguranca",
 "certame": "ANPD", "tipo": "SITUACAO_PROBLEMA", "formacao": "TI",
 "materia": "Segurança da Informação e Proteção de Dados", "assunto": "Incidente de segurança em órgão público",
 "titulo": "TI: ataque de ransomware em sistema que guarda dados de cidadãos",
 "enunciado": "Um órgão público teve o sistema de cadastro de cidadãos paralisado por ransomware. A investigação preliminar encontrou: credenciais de administrador compartilhadas entre servidores, ausência de autenticação em dois fatores, backups semanais armazenados na mesma rede e inexistência de registro de acessos. Há indícios de cópia de dados antes da criptografia. Na qualidade de especialista com formação em Tecnologia da Informação, elabore texto, de até 20 linhas, que: (1) indique as falhas de segurança e de governança evidenciadas; (2) descreva as ações imediatas de contenção, recuperação e comunicação; (3) proponha medidas técnicas e administrativas para reduzir o risco de novos incidentes.",
 "limiteLinhas": 20, "pontuacaoMaxima": 20,
 "respostaModelo": "As falhas evidenciadas são de controle de acesso (credenciais compartilhadas, sem autenticação multifator e sem privilégio mínimo), de resiliência (backup na mesma rede, vulnerável ao mesmo ataque) e de rastreabilidade (ausência de logs), o que contraria o dever de adotar medidas de segurança aptas a proteger os dados (LGPD, arts. 6º, VII, e 46) e de manter registro das operações (art. 37).\nNa resposta imediata, o órgão deve acionar o plano de resposta a incidentes: isolar os sistemas afetados, preservar evidências, revogar e trocar credenciais, restaurar a partir de cópias íntegras e verificadas e avaliar o alcance do vazamento. Havendo risco ou dano relevante aos titulares, deve comunicar a ANPD e os titulares em prazo razoável, descrevendo os dados afetados, os titulares envolvidos, os riscos e as medidas adotadas (art. 48).\nPara reduzir o risco, recomendam-se autenticação multifator, contas nominais com privilégio mínimo e revisão periódica de acessos; backups com cópia isolada ou imutável e testes de restauração; registro e monitoramento de logs; segmentação de rede e gestão de vulnerabilidades; criptografia dos dados. No plano administrativo: política de segurança, treinamento, plano de continuidade, relatório de impacto quando exigido (art. 38) e programa de governança (art. 50).",
 "errosComuns": [
  "Tratar o caso só como problema técnico, sem a comunicação à ANPD e aos titulares exigida pela LGPD.",
  "Propor \"pagar o resgate\" como solução, sem plano de recuperação e sem avaliar o vazamento.",
  "Listar ferramentas sem relacioná-las às falhas descritas (MFA para credenciais fracas, backup isolado para o backup exposto, logs para a falta de rastreabilidade).",
  "Omitir medidas administrativas (política, treinamento, governança).",
  "Citar prazo fixo de comunicação como se estivesse na LGPD: o art. 48, § 1º, fala em prazo razoável, conforme definido pela autoridade nacional.",
  "Ultrapassar 20 linhas com generalidades."],
 "fundamento": LEG + "Lei 13.709/2018 (LGPD): art. 6º, VII e VIII (segurança e prevenção); art. 37 (registro das operações de tratamento); art. 38 (relatório de impacto); art. 46 (medidas de segurança técnicas e administrativas); art. 48 e § 1º (comunicação do incidente à autoridade nacional e ao titular, em prazo razoável, com o conteúdo mínimo indicado); art. 50 (boas práticas e governança).",
 "criterios": crit_sit(
   "Identifica as quatro falhas apresentadas (credenciais compartilhadas, ausência de segundo fator, backup na mesma rede, falta de logs) e reconhece o caso como incidente de segurança com indício de vazamento, atendendo aos três itens do enunciado.",
   "Fundamenta nos arts. 46 e 48 da LGPD (e, se citar, nos arts. 6º, VII, 37, 38 e 50), indicando o conteúdo mínimo da comunicação e a noção de prazo razoável; não inventa prazos nem dispositivos.",
   "Apresenta ações de contenção, recuperação e comunicação na sequência adequada e medidas técnicas (MFA, privilégio mínimo, backup isolado/imutável, logs, segmentação, criptografia) e administrativas (política, treinamento, continuidade, governança)."),
 "ordem": 7})

T.append({
 "codigo": "anpd-situacao-dados-regulacao-regulamento",
 "certame": "ANPD", "tipo": "SITUACAO_PROBLEMA", "formacao": "DADOS_REGULACAO",
 "materia": "Regulação e Dados", "assunto": "Processo regulatório baseado em evidências",
 "titulo": "Dados e Regulação: crescimento de reclamações sobre reconhecimento facial",
 "enunciado": "A área de fiscalização da ANPD observou, nos últimos dois anos, aumento expressivo de reclamações sobre o uso de reconhecimento facial para controle de entrada em condomínios, escolas e estabelecimentos comerciais. Os dados de reclamações, fiscalizações e de pesquisas são heterogêneos e há opiniões divergentes sobre editar norma específica. Na qualidade de especialista em regulação e análise de dados, elabore texto, de até 20 linhas, que: (1) proponha como usar os dados disponíveis para dimensionar o problema; (2) descreva as etapas do processo regulatório para decidir se e como regular, destacando participação social; (3) indique como monitorar e avaliar os resultados da medida adotada.",
 "limiteLinhas": 20, "pontuacaoMaxima": 20,
 "respostaModelo": "Primeiro, é preciso dimensionar o problema com evidências: consolidar e padronizar as bases (reclamações, processos de fiscalização, notícias e estudos), definir indicadores como volume de reclamações por setor, número de titulares afetados, presença de dados sensíveis ou de crianças e reincidência, e verificar a qualidade e o viés dos dados antes de tirar conclusões. A análise deve separar o que é sintoma de conduta irregular do que é lacuna normativa.\nHavendo indício de que a norma é a resposta adequada, a ANPD deve inseri-la na agenda regulatória e realizar a Análise de Impacto Regulatório, que define o problema, compara alternativas (orientação, guia de boas práticas, fiscalização ou regulamento) e estima custos e benefícios, em respeito à adequação entre meios e fins. Em seguida, a minuta e o relatório de AIR vão à consulta pública, com prazo mínimo de 45 dias, salvo urgência motivada, podendo haver audiência pública. A decisão final é colegiada, motivada nos pressupostos de fato e de direito, e os relatórios de participação são divulgados.\nAprovada a medida, é preciso definir desde logo indicadores e metas (redução de reclamações, adequação dos agentes, incidentes), linha de base, responsável e prazo de revisão, e publicar os resultados para possibilitar ajustes ou revogação.",
 "errosComuns": [
  "Propor editar o regulamento direto, sem diagnóstico com dados nem comparação de alternativas (AIR).",
  "Tratar a consulta pública como etapa opcional ou apenas informativa.",
  "Esquecer que a decisão regulatória é colegiada e deve ser motivada.",
  "Não definir indicadores de monitoramento e avaliação ex post.",
  "Falar de análise de dados de forma genérica (\"usar big data\") sem indicar indicadores, qualidade e viés.",
  "Citar prazo da consulta pública sem certeza (45 dias é o mínimo, salvo urgência motivada)."],
 "fundamento": LEG + "Lei 13.848/2019: art. 4º (adequação entre meios e fins); art. 5º (indicação dos pressupostos de fato e de direito das decisões); art. 6º (Análise de Impacto Regulatório); art. 7º (decisão colegiada); art. 9º (consulta pública, mínimo de 45 dias salvo urgência motivada); art. 10 (audiência pública); art. 12 (divulgação dos relatórios de participação); art. 21 (agenda regulatória). Lei 13.709/2018 (LGPD): art. 55-J, XIII e XIV (regulamentos e oitiva da sociedade).",
 "criterios": crit_sit(
   "Identifica a necessidade de diagnóstico com dados (padronização, indicadores, qualidade e viés) antes de regular e entende o processo regulatório como sequência de etapas, atendendo aos três itens do enunciado.",
   "Fundamenta nas etapas legais: agenda regulatória, AIR (art. 6º), consulta pública prévia (art. 9º), audiência (art. 10), decisão colegiada e motivada (arts. 5º e 7º) e adequação entre meios e fins (art. 4º), sem erro de número ou de prazo.",
   "Propõe plano de monitoramento e avaliação com indicadores, linha de base, metas, responsáveis e revisão, e indica alternativas ao regulamento (orientação, guia, fiscalização) comparadas na AIR."),
 "ordem": 8})

T.append({
 "codigo": "anpd-situacao-qualquer-priorizacao-fiscalizacao",
 "certame": "ANPD", "tipo": "SITUACAO_PROBLEMA", "formacao": "QUALQUER",
 "materia": "Regulação e Fiscalização", "assunto": "Priorização da atuação fiscalizatória",
 "titulo": "Qualquer formação: três demandas na mesma semana e recursos limitados",
 "enunciado": "Na mesma semana, a ANPD recebeu: (a) comunicação de vazamento de dados de saúde de milhares de pacientes de uma rede privada de hospitais; (b) reclamação individual de um titular que continua recebendo mensagens promocionais de uma loja após pedir a eliminação de seus dados; (c) denúncia de que uma rede social utiliza dados de adolescentes para direcionar publicidade. A equipe é pequena e não pode atuar em tudo ao mesmo tempo. Na qualidade de especialista em regulação de proteção de dados, elabore texto, de até 20 linhas, que: (1) proponha critérios para priorizar as demandas; (2) indique como você classificaria cada uma e o tipo de atuação adequado; (3) explique as garantias que a ANPD deve observar ao atuar.",
 "limiteLinhas": 20, "pontuacaoMaxima": 20,
 "respostaModelo": "A priorização deve usar critérios objetivos e públicos de risco: gravidade e natureza da infração e dos direitos afetados, número de titulares, presença de dados sensíveis ou de crianças e adolescentes, grau do dano, reincidência, cooperação do agente e medidas corretivas já adotadas, além do impacto de uma decisão como precedente para o setor.\nPor esses critérios, o vazamento de dados de saúde (a) é a demanda mais urgente: envolve dado sensível, muitos titulares e risco imediato; exige verificar a comunicação do incidente, as medidas de contenção e determinar providências ao controlador. A denúncia de perfilamento de adolescentes para publicidade (c) vem em seguida: a lei veda a criação de perfis comportamentais de crianças e adolescentes para direcionar publicidade comercial, e a atuação pode ser estratégica e de efeito setorial. A reclamação individual (b) pode seguir o fluxo ordinário: o titular deve primeiro reclamar ao controlador, e a ANPD aprecia a petição se a reclamação não for solucionada; também podem ser úteis orientação e agregação de casos semelhantes.\nEm todas, a atuação deve ser proporcional e responsiva, priorizando orientação e correção quando suficientes e sanção quando necessário, sempre em processo que assegure contraditório, ampla defesa e recurso, com decisão motivada, de modo gradativo e adequado às peculiaridades do caso.",
 "errosComuns": [
  "Priorizar por ordem de chegada ou por repercussão na imprensa, sem critérios de risco.",
  "Propor sanção máxima imediata, sem processo com contraditório e ampla defesa.",
  "Ignorar que dados de saúde são sensíveis e que adolescentes têm proteção reforçada.",
  "Descartar a reclamação individual (b) ou, ao contrário, tratá-la como prioridade máxima sem critério.",
  "Não explicar a atuação responsiva (orientar, corrigir e, se preciso, sancionar).",
  "Citar valor de multa ou prazo sem ter certeza do dispositivo."],
 "fundamento": LEG + "Lei 13.709/2018 (LGPD): art. 5º, II (dado sensível); art. 11; art. 48 (comunicação de incidente e providências da autoridade); art. 52, § 1º (sanções após procedimento com ampla defesa, de forma gradativa, considerados gravidade, boa-fé, reincidência, grau do dano, cooperação, medidas corretivas e proporcionalidade); art. 55-J, IV e V (fiscalização e petições de titular após reclamação não solucionada). Lei 13.848/2019, art. 4º (adequação entre meios e fins). Lei 15.211/2025: art. 26 (vedação de perfis comportamentais de crianças e adolescentes para direcionar publicidade comercial); art. 34, § 2º (abordagem responsiva e tratamento proporcional).",
 "criterios": crit_sit(
   "Reconhece a natureza de cada demanda (incidente com dado sensível, direito individual do titular, tratamento de dados de adolescentes para publicidade) e entende que a priorização é feita por risco, atendendo aos três itens do enunciado.",
   "Apoia os critérios no art. 52, § 1º, da LGPD, na competência do art. 55-J, IV e V, no art. 48 e na vedação de perfilamento de crianças e adolescentes para publicidade (Lei 15.211/2025, art. 26), sem citar dispositivo inexistente.",
   "Propõe ordem e tipo de atuação coerentes para (a), (b) e (c) e as garantias do processo (contraditório, ampla defesa, recurso, motivação, proporcionalidade e atuação responsiva)."),
 "ordem": 9})


# ---------------- DEMAIS CERTAMES ----------------
def pesos(total, fracoes):
    """Divide os pontos pelos critérios (inteiros, no mínimo 1, somando o total)."""
    p = [max(1, round(total * f)) for f in fracoes]
    p[0] += total - sum(p)
    return p

def crit_limite(limite, minimo):
    faixa = f"de {minimo} a {limite} linhas" if minimo else f"de no máximo {limite} linhas"
    return (f"Texto {faixa}, no gênero pedido e sem identificação do autor. Nota cheia se respeitou; "
            "parcial se houve pequena falha; zero se ficou muito fora da faixa ou fugiu do gênero.")

# Base legal das questões e situações-problema sem fundamento próprio na chamada (redação não leva).
FUNDAMENTOS = {
    'PC-AM': 'CPP, arts. 4º a 23 (inquérito policial) e art. 39, § 5º (dispensa do inquérito). Lei 12.830/2013, art. 2º, § 1º (condução pelo delegado). Súmula Vinculante 14 (acesso do defensor às provas já documentadas).',
    'PC-PA': 'Constituição Federal, art. 5º, LXI. CPP, arts. 301, 302, 306 e 310 (flagrante e audiência de custódia) e arts. 311 e 312 (prisão preventiva).',
    'SEFAZ-AC': 'CTN, art. 142 (lançamento), art. 149 (lançamento de ofício), art. 150, § 4º, art. 173 (decadência) e art. 174 (prescrição).',
    'IPAM-PORTO-VELHO': 'Constituição Federal, art. 40, caput (equilíbrio financeiro e atuarial). Lei 9.717/1998, art. 1º (avaliação atuarial e regras gerais dos regimes próprios).',
    'SEDUC-AM': 'Lei 9.394/1996 (LDB), art. 13, III e IV (zelar pela aprendizagem e estabelecer estratégias de recuperação).',
    'SEDUC-PA': 'Lei 8.069/1990 (ECA), art. 56, II (comunicação ao Conselho Tutelar de faltas reiteradas e evasão). Lei 9.394/1996 (LDB), art. 12, VIII (notificação das faltas).',
    'CREA-AM': 'Lei 5.194/1966, art. 6º (exercício ilegal) e art. 16 (placa na obra). Lei 6.496/1977, arts. 1º e 2º (ART).',
    'POLITEC-RO': 'CPP, art. 6º, I (preservação do local), arts. 158-A a 158-F (cadeia de custódia) e art. 169 (exame do local).',
}

def montar(codigo, certame, tipo, materia, assunto, titulo, enunciado, formato, limite, minimo, pontos, modelo, erros, dominio, segundo, terceiro=None, fundamento=None):
    if tipo == "REDACAO":
        v = pesos(pontos, [.35, .2, .2, .15, .1])
        criterios = [
            ("Domínio do tema e desenvolvimento do conteúdo", dominio),
            ("Argumentação e posicionamento", segundo),
            ("Estrutura textual e coesão", "Introdução que apresenta o tema, desenvolvimento em parágrafos encadeados e conclusão coerente, com bom uso de conectivos e sem repetições."),
            ("Expressão e gramática", "Registro formal, clareza, concordância, regência, pontuação e ortografia conforme a norma-padrão."),
            ("Extensão e gênero", crit_limite(limite, minimo))]
    else:
        v = pesos(pontos, [.3, .2, .2, .1, .1, .1])
        criterios = [
            ("Domínio do conteúdo", dominio),
            ("Precisão dos conceitos e do fundamento", segundo),
            ("Aplicação ao caso e completude", terceiro),
            ("Estrutura textual e coesão", "Resposta direta, organizada na ordem das perguntas, com parágrafos encadeados."),
            ("Expressão e gramática", "Registro formal, clareza e correção gramatical conforme a norma-padrão."),
            ("Extensão", crit_limite(limite, minimo))]
    ordem = 1 + sum(1 for t in T if t["certame"] == certame)
    T.append({"codigo": codigo, "certame": certame, "tipo": tipo, "formacao": None,
              "materia": materia, "assunto": assunto, "titulo": titulo,
              "enunciado": enunciado + "\n\n" + formato + " Tema autoral de treino: o próximo edital pode mudar o formato.",
              "limiteLinhas": limite, "linhasMinimas": minimo, "pontuacaoMaxima": pontos,
              "respostaModelo": "\n".join(modelo), "errosComuns": erros,
              "fundamento": fundamento or (None if tipo == "REDACAO" else FUNDAMENTOS.get(certame)),
              "ordem": ordem,
              "criterios": [{"nome": n, "pontosMax": q, "descricao": d} for (n, d), q in zip(criterios, v)]})

# --- PM-AM (FGV, Edital 01/2021, Soldado): questão de até 15 linhas + redação de até 30, 5 pts cada na prova
F_PM = "Cargo de referência: Soldado PM-AM, formato do Edital 01/2021 (FGV), em que cada texto valia 5 pontos; aqui a autoavaliação usa escala de 10."
montar("pmam-questao-promocao-pracas", "PM-AM", "QUESTAO", "Legislação Institucional", "Promoção de praças (Lei 4.044/2014)",
 "Questão: critérios de promoção dos praças",
 "Sobre a carreira de praças militares do Amazonas, responda: (1) quais são os critérios de promoção previstos na Lei 4.044/2014; (2) o que caracteriza a promoção por bravura; (3) em que datas ocorrem, em regra, as promoções por antiguidade.",
 F_PM, 15, None, 10,
 ["A Lei Estadual 4.044/2014, que reestrutura a carreira de praças militares do Amazonas, prevê promoções por antiguidade, por bravura, especial à graduação ou ao posto imediato e post mortem (art. 5º).",
  "A promoção por antiguidade se dá pela inclusão do praça no Quadro Normal de Acesso ou no Quadro Especial de Acesso, atendidos os requisitos legais (art. 7º).",
  "A promoção por bravura é ato discricionário da Administração Militar e resulta de ações incomuns de coragem e audácia que ultrapassam os limites normais do cumprimento do dever (art. 9º).",
  "Já a promoção post mortem é garantida, excepcionalmente, ao militar que vier a falecer em serviço, nos termos da Constituição do Estado (art. 12).",
  "As promoções são efetuadas anualmente por ato do Governador, e as por antiguidade ocorrem em 21 de abril, 25 de agosto e 31 de dezembro (art. 13)."],
 ["Confundir os quatro critérios do art. 5º ou incluir \"merecimento\", que não está na lista.",
  "Tratar a bravura como direito automático: é ato discricionário.",
  "Trocar as datas das promoções por antiguidade.",
  "Misturar a carreira de praças com a de oficiais."],
 "Lista os quatro critérios do art. 5º e responde aos três itens.",
 "Caracteriza corretamente a bravura (discricionariedade, coragem e audácia além do dever) e informa as três datas.",
 "Organiza a resposta item a item, sem informação estranha à pergunta, e menciona os quadros de acesso ou a promoção post mortem com acerto.",
 fundamento="Conferido em docs/legislacao: Lei Estadual 4.044/2014, arts. 5º, 7º, 9º, 12 e 13.")

montar("pmam-redacao-seguranca-cidadania", "PM-AM", "REDACAO", "Redação", "Segurança pública e cidadania",
 "Redação: polícia próxima da comunidade",
 "A segurança pública depende da atuação policial e também da confiança da população. Redija um texto dissertativo-argumentativo sobre o tema \"Segurança pública e cidadania: a importância da aproximação entre a polícia e a comunidade\".",
 F_PM, 30, None, 10,
 ["A segurança pública é um dever do Estado, mas também envolve toda a sociedade. Sem a confiança da população, a polícia perde informação, legitimidade e capacidade de prevenir o crime, passando a agir apenas depois que o dano já ocorreu.",
  "A aproximação com a comunidade altera essa lógica. Quando o policial conhece o bairro, suas lideranças e seus problemas, consegue identificar riscos antes que se transformem em violência. O morador, por sua vez, sente-se seguro para denunciar, orientar e colaborar. No Amazonas, onde há comunidades distantes e de difícil acesso, essa presença próxima é ainda mais necessária.",
  "Essa relação, porém, não nasce de discursos. Exige respeito aos direitos fundamentais, uso proporcional da força, transparência diante de abusos e capacitação permanente. Exige também que outras políticas públicas, como educação, iluminação, esporte e assistência social, cheguem aos territórios vulneráveis, pois a polícia sozinha não resolve as causas da violência.",
  "Portanto, a segurança se fortalece quando a polícia é vista como parceira da cidadania. Para isso, o Estado deve investir em policiamento comunitário, formação ética, canais de escuta e integração entre serviços, enquanto a sociedade participa e fiscaliza."],
 ["Defender violência policial ou, no extremo oposto, tratar toda ação policial como abuso.",
  "Texto só descritivo, sem tese.",
  "Conclusão sem proposta concreta.",
  "Usar dados estatísticos inventados."],
 "Discute a relação entre polícia, confiança da população e cidadania, com exemplos pertinentes.",
 "Defende tese clara sobre a aproximação e propõe medidas concretas e compatíveis com direitos fundamentais.")

# --- PC-AM (FGV, Edital 02/2021): uma questão de até 15 linhas, 10 pontos
montar("pcam-questao-inquerito-policial", "PC-AM", "QUESTAO", "Direito Processual Penal", "Inquérito policial",
 "Questão: finalidade e características do inquérito policial",
 "Explique a finalidade do inquérito policial e três de suas características, indicando se eventual irregularidade no inquérito contamina, em regra, a ação penal.",
 "Cargo de referência: Investigador PC-AM, formato do Edital 02/2021 (FGV): uma questão de até 15 linhas, valendo 10 pontos.", 15, None, 10,
 ["O inquérito policial é o procedimento administrativo, conduzido pela polícia judiciária sob a presidência do delegado, destinado a apurar a autoria e a materialidade de uma infração penal, fornecendo elementos para que o titular da ação penal decida se a propõe.",
  "Entre suas características, é inquisitivo, pois não há contraditório pleno nessa fase, embora o investigado conserve seus direitos fundamentais e a assistência de advogado. É escrito, já que os atos são documentados. É sigiloso na medida necessária à investigação, sem impedir o acesso do defensor às provas já documentadas. Também é dispensável, porque a ação penal pode ser proposta com base em outros elementos suficientes.",
  "Como peça informativa, eventuais irregularidades do inquérito não anulam, em regra, a ação penal. A prova obtida por meio ilícito, contudo, não pode ser usada."],
 ["Dizer que o inquérito tem contraditório e ampla defesa plenos.",
  "Afirmar que o delegado pode arquivar o inquérito por conta própria.",
  "Confundir inquérito (investigação) com processo (julgamento).",
  "Citar menos de três características ou apenas nomeá-las sem explicar."],
 "Define finalidade (autoria e materialidade, subsídio à ação penal) e explica três características.",
 "Usa os conceitos corretos (inquisitivo, escrito, sigiloso, dispensável) e não atribui ao delegado poderes que ele não tem.",
 "Responde à pergunta sobre irregularidade: em regra não contamina a ação penal, com a ressalva da prova ilícita.")

# --- IPAM Porto Velho (IBADE, Edital 001/2026): duas questões de 50 pontos no nível superior
montar("ipam-questao-equilibrio-previdenciario", "IPAM-PORTO-VELHO", "QUESTAO", "Previdência do servidor", "Regime próprio de previdência",
 "Questão: equilíbrio financeiro e atuarial no regime próprio",
 "Um instituto municipal de previdência constata que as despesas com aposentadorias crescem mais rápido do que as receitas. Explique o que são equilíbrio financeiro e equilíbrio atuarial e indique medidas de gestão para preservar o regime próprio.",
 "Cargo de referência: nível superior do IPAM, Edital 001/2026 (IBADE): questões de 50 pontos; a extensão de 30 linhas é uma escolha de treino.", 30, None, 50,
 ["O regime próprio de previdência protege os servidores titulares de cargo efetivo e precisa ser sustentável no presente e no futuro, pois os compromissos assumidos se estendem por décadas.",
  "O equilíbrio financeiro é a suficiência das receitas para pagar as despesas de cada exercício. O equilíbrio atuarial olha o longo prazo: compara o valor presente das contribuições e dos ativos com o valor presente dos benefícios futuros, considerando hipóteses como expectativa de vida, idade de ingresso, rotatividade, crescimento salarial e taxa de retorno dos investimentos. Um regime pode ter caixa hoje e, ainda assim, apresentar déficit atuarial.",
  "Diante do crescimento das despesas, o instituto deve realizar a avaliação atuarial periódica com base cadastral atualizada, revisar as hipóteses, cobrar o repasse integral e pontual das contribuições, diversificar os investimentos com segurança e liquidez, combater pagamentos indevidos por meio de recenseamento e controles e, se necessário, propor ao ente um plano de amortização do déficit ou a revisão de alíquotas, na forma da lei.",
  "A transparência perante segurados, conselhos e órgãos de controle completa a gestão, pois permite corrigir rumos antes que o desequilíbrio comprometa o pagamento dos benefícios."],
 ["Tratar os dois equilíbrios como sinônimos.",
  "Propor apenas aumentar contribuições, sem medidas de gestão e controle.",
  "Afirmar percentuais de alíquota sem certeza.",
  "Esquecer a avaliação atuarial."],
 "Distingue equilíbrio financeiro (exercício) de atuarial (longo prazo) e reconhece o papel da avaliação atuarial.",
 "Cita hipóteses atuariais pertinentes, sem inventar números ou dispositivos.",
 "Propõe medidas de gestão viáveis (recadastramento, repasses, investimentos, amortização, transparência).")

# ---- redações dos demais certames ----
def red(codigo, certame, titulo, assunto, proposta, formato, limite, minimo, pontos, modelo, erros, dominio, argumento):
    montar(codigo, certame, "REDACAO", "Redação", assunto, titulo,
           proposta + " Redija um texto dissertativo-argumentativo, com tese e argumentos.", formato, limite, minimo, pontos,
           modelo, erros, dominio, argumento)

GERAIS = ["Fugir do tema ou apenas repetir a proposta.", "Não apresentar tese.",
          "Inventar dados, leis ou citações.", "Conclusão que só repete a introdução."]

red("pf-redacao-crimes-digitais", "PF", "Redação: criminalidade digital e cooperação", "Crimes cibernéticos",
 "Golpes, invasões de sistemas e exploração de vítimas pela internet ultrapassam fronteiras. Trate do tema \"O enfrentamento dos crimes digitais exige cooperação e proteção de direitos\".",
 "Referência: Edital 1/2025 (Cebraspe) da carreira policial federal: texto de até 30 linhas, 20 pontos, mínimo de 10 pontos.", 30, None, 20,
 ["A internet aproximou pessoas e negócios, mas também deu escala a crimes antigos e criou outros. Golpes financeiros, sequestro de dados e exploração de crianças podem partir de um país e atingir vítimas em outro, o que desafia a investigação tradicional.",
  "Nesse cenário, a cooperação é indispensável. Provas digitais são voláteis e costumam estar em servidores de empresas privadas ou fora do território nacional. Sem troca rápida de informações entre polícias, Ministério Público, Judiciário, provedores e organismos internacionais, os rastros desaparecem antes de serem preservados. Internamente, a especialização das equipes e a perícia são igualmente decisivas.",
  "A eficiência, entretanto, não autoriza vigilância sem limites. A investigação deve respeitar a privacidade, o sigilo das comunicações, a necessidade de ordem judicial quando exigida e a cadeia de custódia, sob pena de violar direitos e invalidar a prova.",
  "Portanto, enfrentar o crime digital exige unir capacidade técnica, cooperação e legalidade. A prevenção, por meio da educação da população para reconhecer golpes e proteger suas contas, completa essa estratégia."],
 GERAIS, "Explica a transnacionalidade e a prova digital e trata de cooperação e direitos.", "Sustenta que eficiência e direitos se complementam, com propostas concretas.")

red("prf-redacao-seguranca-viaria", "PRF", "Redação: segurança viária como responsabilidade de todos", "Trânsito e cidadania",
 "Mortes no trânsito não são fatalidades inevitáveis. Trate do tema \"Fiscalização, educação e infraestrutura na redução dos sinistros de trânsito\".",
 "Referência: Edital 1/2021 (Cebraspe) da PRF: texto de até 30 linhas, 20 pontos, mínimo de 10 pontos.", 30, None, 20,
 ["Chamar de acidente toda colisão nas estradas sugere que nada poderia ter sido feito. Excesso de velocidade, álcool, cansaço, ultrapassagens proibidas e má conservação das vias mostram que grande parte dos sinistros é previsível e, portanto, evitável.",
  "A fiscalização é o instrumento de efeito mais imediato. A presença policial e o uso de equipamentos tornam real a possibilidade de punição e desestimulam condutas de risco, além de permitir o socorro e o combate a outros crimes nas rodovias. Seu efeito, porém, diminui se o motorista só obedece à regra onde sabe que há controle.",
  "Por isso, a educação precisa ser permanente e começar antes da habilitação, formando cidadãos que entendam o trânsito como espaço coletivo. Ao mesmo tempo, sinalização, acostamento, pontos de descanso e manutenção reduzem a chance de que um erro humano se transforme em tragédia.",
  "Assim, a redução das mortes depende da soma de fiscalização inteligente, orientada por dados, educação contínua e infraestrutura segura. Cabe ao poder público coordenar essas frentes e a cada condutor assumir sua parte."],
 GERAIS, "Relaciona as três frentes (fiscalização, educação, infraestrutura) à redução de sinistros.", "Defende tese sobre responsabilidade compartilhada, sem números inventados.")

red("pcac-redacao-violencia-mulher", "PC-AC", "Redação: rede de proteção à mulher", "Violência doméstica",
 "A denúncia é só o começo do caminho de quem sofre violência. Trate do tema \"O papel da Polícia Civil e da rede de proteção no enfrentamento da violência contra a mulher\".",
 "Cargos de referência: Agente e Escrivão, Edital 001/2017 (IBADE): texto de 20 pontos, mínimo de 10; a extensão de 30 linhas é uma escolha de treino.", 30, None, 20,
 ["A violência contra a mulher costuma acontecer dentro de casa, é praticada por quem mantém vínculo com a vítima e se repete antes de chegar à delegacia. Por isso, não pode ser tratada como conflito privado: é violação de direitos que exige resposta do Estado.",
  "A Polícia Civil ocupa posição central nessa resposta. Um atendimento acolhedor, sem julgamentos, permite registrar o fato, reunir provas, avaliar o risco e encaminhar rapidamente o pedido de proteção. Quando o servidor desacredita a vítima ou a obriga a repetir várias vezes o relato, produz nova violência e afasta outras mulheres.",
  "A investigação, contudo, não basta. Muitas permanecem com o agressor por dependência financeira, medo ou falta de abrigo. É preciso integrar polícia, saúde, assistência social, Defensoria, Ministério Público e Judiciário, com informação clara sobre cada serviço e acompanhamento das medidas concedidas.",
  "Enfrentar essa violência exige, portanto, atendimento especializado, atuação em rede e prevenção nas escolas e comunidades. Proteger a vítima é condição para que a punição do agressor seja efetiva."],
 GERAIS, "Trata do atendimento policial e da rede de proteção com exemplos pertinentes.", "Argumenta que a repressão precisa de acolhimento e integração.")

red("pmac-redacao-policiamento-comunitario", "PM-AC", "Redação: prevenção e policiamento comunitário", "Segurança pública",
 "Prevenir o crime é tão importante quanto reprimi-lo. Trate do tema \"Policiamento comunitário como estratégia de prevenção da violência\".",
 "Referência: prova de Oficial de 2023 (Idecan): redação de 20 a 30 linhas, 20 pontos, mínimo de 10. O edital para Soldado ainda não saiu.", 30, 20, 20,
 ["Durante muito tempo, a eficiência policial foi medida pelo número de prisões e pela rapidez com que se atendia uma ocorrência. Essa resposta é necessária, mas chega quando a vítima já existe. O policiamento comunitário propõe agir antes, aproximando o policial dos problemas que alimentam a violência.",
  "Nesse modelo, equipes permanecem na mesma área, conhecem moradores, comerciantes, escolas e lideranças e passam a identificar padrões: um ponto mal iluminado, um conflito entre vizinhos que se agrava, um horário em que os assaltos se concentram. Com essas informações, o emprego do efetivo deixa de ser aleatório e pode ser planejado.",
  "A proximidade também reconstrói confiança. A população que se sente respeitada denuncia mais e colabora com as investigações, enquanto o policial percebe que não atua sozinho. No Acre, com áreas de fronteira e comunidades afastadas, esse vínculo é um recurso valioso.",
  "Há, porém, limites. A estratégia fracassa quando vira apenas propaganda, quando as equipes são trocadas com frequência ou quando outros órgãos não respondem às demandas levantadas. Iluminação, esporte, saúde e assistência dependem de políticas que a polícia não controla.",
  "Também importa avaliar resultados. Reuniões periódicas com a comunidade, registro das demandas e acompanhamento dos índices de cada área mostram o que funciona e permitem corrigir a rota, em vez de repetir ações apenas por hábito. A transparência desses dados fortalece o controle social e a credibilidade da instituição.",
  "Conclui-se que o policiamento comunitário é eficaz quando conta com continuidade, formação específica, metas de prevenção e integração com o poder público. Mais do que um projeto isolado, deve orientar a forma de a instituição se relacionar com a sociedade, sem abandonar a repressão ao crime."],
 GERAIS, "Explica o que é o policiamento comunitário e por que previne a violência.", "Apresenta vantagens e limites e conclui com medidas concretas.")

red("seducto-redacao-inclusao-digital", "SEDUC-TO", "Redação: tecnologia na escola com inclusão", "Educação e tecnologia",
 "A tecnologia pode ampliar ou aprofundar desigualdades na escola. Trate do tema \"Inclusão digital como condição para uma educação de qualidade\".",
 "Referência: Edital 001/2023 (FGV): texto de 20 a 30 linhas, 30 pontos, mínimo de 15.", 30, 20, 30,
 ["A tecnologia passou a fazer parte da forma como se estuda, trabalha e exerce a cidadania. A escola que a ignora prepara o aluno para um mundo que já não existe; a que a adota sem cuidado, porém, pode aumentar a distância entre quem tem acesso e quem não tem.",
  "Inclusão digital vai além de distribuir equipamentos. Um estudante com celular, mas sem conexão estável, sem espaço para estudar ou sem orientação para pesquisar, continua excluído. Em estados com grandes distâncias e comunidades rurais, como o Tocantins, a infraestrutura é o primeiro obstáculo a superar.",
  "O segundo é a formação docente. O computador não ensina sozinho: cabe ao professor planejar atividades em que a ferramenta ajude a investigar, produzir textos, resolver problemas e checar informações. Sem formação continuada e tempo para planejar, a tela apenas substitui o quadro, sem melhorar a aprendizagem.",
  "Há ainda a educação para o uso crítico. Desinformação, exposição de dados e violência virtual atingem crianças e adolescentes, e a escola é o lugar adequado para discutir segurança, respeito e responsabilidade, em parceria com as famílias.",
  "A gestão escolar, por sua vez, precisa garantir manutenção, suporte técnico e acessibilidade, para que estudantes com deficiência também participem. Sem essas condições, laboratórios novos logo se tornam salas fechadas e o investimento se perde. Ouvir professores e alunos ajuda a escolher recursos que respondam a necessidades reais.",
  "Portanto, a inclusão digital é condição para a qualidade quando combina acesso, formação e orientação. Cabe ao poder público investir em conectividade e manutenção e às escolas integrar a tecnologia ao projeto pedagógico, para que ela reduza desigualdades em vez de reproduzi-las."],
 GERAIS, "Relaciona acesso, formação docente e uso crítico à qualidade da educação.", "Defende que equipamento sozinho não inclui e propõe medidas.")

red("sesacre-redacao-vacinacao", "SESACRE", "Redação: vacinação e desinformação", "Saúde pública",
 "A queda da adesão às vacinas ameaça conquistas coletivas. Trate do tema \"Desinformação e cobertura vacinal: desafios para a saúde pública\".",
 "Referência: edital de 2022 (IBFC): texto de 20 a 30 linhas, 20 pontos, mínimo de 10; menos de 20 linhas zerava a prova.", 30, 20, 20,
 ["As vacinas estão entre as intervenções de saúde que mais salvaram vidas. Graças a elas, doenças que antes matavam ou deixavam sequelas tornaram-se raras. Esse sucesso, porém, criou uma armadilha: quem nunca viu essas doenças tende a subestimar o risco que elas representam.",
  "A desinformação explora essa percepção. Mensagens alarmistas, sem fonte e com aparência de notícia, circulam com rapidez e associam vacinas a danos inexistentes. Como a imunização protege não só quem a recebe, mas também quem não pode ser vacinado, cada recusa enfraquece a proteção de toda a comunidade.",
  "Combater o problema apenas com desmentidos é insuficiente. Muitas famílias deixam de vacinar por dificuldade de acesso, horários incompatíveis, falta de transporte ou insegurança não esclarecida. No Acre, onde há comunidades ribeirinhas, indígenas e rurais, a logística pesa tanto quanto a informação.",
  "O Sistema Único de Saúde tem papel decisivo ao levar a vacina até as pessoas, com equipes de atenção primária, busca ativa, ampliação de horários e ações nas escolas. O profissional de saúde, por sua vez, deve ouvir dúvidas com respeito e responder com linguagem simples.",
  "O acompanhamento das cadernetas e o registro correto das doses permitem localizar quem está com o calendário atrasado. Com esses dados, as equipes definem prioridades e planejam campanhas específicas para cada território.",
  "Assim, recuperar a cobertura exige informação confiável, acesso facilitado e vínculo entre serviço e população. Tratar a vacinação como responsabilidade coletiva é o caminho para preservar uma das maiores conquistas da saúde pública."],
 GERAIS, "Trata da proteção coletiva, da desinformação e das barreiras de acesso.", "Propõe ações do sistema de saúde coerentes com os argumentos.")

red("sespapa-redacao-saude-amazonia", "SESPA-PA", "Redação: saúde pública no território amazônico", "Acesso à saúde",
 "Distâncias e desigualdades dificultam o atendimento na região Norte. Trate do tema \"Os desafios do acesso à saúde nas comunidades amazônicas\".",
 "Referência: Edital C-220/2023 (Consulplan), todos os cargos: texto de 20 a 30 linhas, com mínimo de 60%; a escala de 20 pontos é de treino.", 30, 20, 20,
 ["A saúde é direito de todos e dever do Estado, mas exercê-lo é muito diferente para quem mora ao lado de um hospital e para quem depende de horas ou dias de barco até a sede do município. Na Amazônia, a geografia transforma a distância em desigualdade.",
  "O primeiro desafio é levar a atenção primária ao território. Acompanhar gestantes, crianças e pessoas com doenças crônicas evita que problemas simples se agravem e exijam remoções caras e demoradas. Para isso, são necessárias equipes completas, unidades fluviais, agentes comunitários e abastecimento regular.",
  "A fixação de profissionais é outro obstáculo. Baixa estrutura, isolamento e vínculos precários provocam rotatividade, o que rompe o acompanhamento e a confiança da população. Carreira, formação e condições dignas de trabalho reduzem esse problema.",
  "A tecnologia pode ajudar, com telessaúde, prontuários integrados e apoio de especialistas à distância, desde que haja conexão e energia. Nenhuma ferramenta substitui o respeito às culturas indígenas, quilombolas e ribeirinhas, que precisam participar do planejamento das ações.",
  "A organização da rede também importa. Fluxos definidos de referência e transporte sanitário garantem que o paciente grave chegue a tempo ao serviço especializado e retorne com orientação para continuar o tratamento perto de casa. Sem essa articulação, o atendimento se interrompe no meio do caminho.",
  "Portanto, ampliar o acesso exige políticas adaptadas à realidade regional, financiamento adequado e gestão integrada entre União, Estado e municípios. Tratar igualmente territórios tão diferentes é manter a desigualdade; a equidade pede que se invista mais onde chegar é mais difícil."],
 GERAIS, "Identifica barreiras específicas da região e respostas do sistema de saúde.", "Defende a equidade territorial com propostas viáveis.")

red("politecro-redacao-ciencia-forense", "POLITEC-RO", "Redação: ciência forense e justiça", "Atualidades",
 "Decisões justas dependem de provas confiáveis. Trate do tema \"A importância da ciência forense para a justiça criminal\".",
 "Cargo de referência: Agente de Criminalística, Edital 1/2022 (Cebraspe), redação sobre atualidades; extensão e escala são de treino.", 30, None, 20,
 ["Durante séculos, a condenação dependeu quase sempre de confissões e testemunhos, sujeitos ao medo, à pressão e às falhas da memória. A ciência forense acrescenta a essa busca vestígios que podem ser examinados, medidos e conferidos.",
  "A análise de material genético, impressões digitais, armas, documentos e dispositivos eletrônicos permite confirmar hipóteses e também descartá-las. Esse segundo efeito é essencial: uma boa perícia não serve apenas para acusar, mas para impedir que um inocente seja punido.",
  "O valor do exame depende, contudo, do cuidado com o vestígio. Um local mal preservado ou uma amostra sem registro de quem a recebeu e guardou compromete o resultado, por mais moderno que seja o laboratório. Perícia exige método, autonomia técnica, profissionais capacitados e a documentação de cada etapa.",
  "Também é preciso reconhecer limites. Laudos indicam o que os dados permitem afirmar, e não certezas absolutas. Assim, investir em estrutura pericial e em formação é fortalecer a investigação, a defesa e o próprio julgamento."],
 GERAIS, "Explica a contribuição da perícia e a importância da preservação dos vestígios.", "Mostra que a perícia protege tanto a acusação quanto o inocente e reconhece limites.")

red("creaam-redacao-responsabilidade-tecnica", "CREA-AM", "Redação: responsabilidade técnica e segurança", "Ética profissional",
 "Obras sem acompanhamento profissional colocam vidas em risco. Trate do tema \"Responsabilidade técnica e fiscalização profissional a serviço da sociedade\".",
 "Referência: contrato com o Instituto Access (2026), que cita redação para nível médio; o edital não saiu, então extensão e escala são de treino.", 30, None, 20,
 ["Quando um prédio apresenta rachaduras ou uma instalação elétrica provoca incêndio, o prejuízo vai além do proprietário: moradores, vizinhos e trabalhadores são atingidos. Por isso, serviços de engenharia e agronomia não podem ser tratados como simples negócio privado.",
  "A responsabilidade técnica identifica quem projetou, executou ou acompanhou o serviço e responde por ele. Esse registro protege o contratante, valoriza o profissional habilitado e permite apurar falhas.",
  "A fiscalização profissional complementa essa garantia ao verificar se há pessoa habilitada onde a lei exige. Seu papel não é apenas punir: orientar obras irregulares a se ajustarem evita danos antes que ocorram. Para ser legítima, deve agir com critérios iguais para todos, registrar os fatos e assegurar o direito de defesa.",
  "Portanto, responsabilidade técnica e fiscalização formam uma proteção coletiva. Ampliar a informação da população sobre a importância de contratar profissionais habilitados é tão necessário quanto intensificar as visitas aos canteiros."],
 GERAIS, "Relaciona responsabilidade técnica e fiscalização à segurança da sociedade.", "Defende a fiscalização orientadora, com direito de defesa.")

# ---- casos e questões específicas ----
montar("politecro-caso-local-de-crime", "POLITEC-RO", "SITUACAO_PROBLEMA", "Criminalística", "Local de crime e cadeia de custódia",
 "Perito: preservação e exame de um local de crime",
 "Em uma residência, há uma vítima de morte violenta, marcas de sangue, um projétil no chão e familiares circulando pelo cômodo quando a equipe pericial chega. Explique, na ordem, o que deve ser preservado, coletado e registrado e por que isso importa para a prova.",
 "Cargo de referência: Perito Criminal, Edital 1/2022 (Cebraspe): questões de até 30 linhas sobre Criminalística, 25 pontos cada.", 30, None, 25,
 ["A primeira providência é isolar o cômodo e as vias de acesso, retirar familiares e curiosos e limitar a entrada às pessoas necessárias, registrando quem entrou e o que foi alterado antes da chegada da equipe. O socorro à vítima tem prioridade; constatada a morte, o corpo não deve ser movido antes do exame. A preservação evita a destruição, a contaminação ou o acréscimo de vestígios.",
  "Em seguida, o local deve ser observado e documentado antes de qualquer toque: fotografias do geral para o detalhe, com escala e numeração dos vestígios, croqui com distâncias e anotação das condições de iluminação, portas e janelas. As alterações provocadas pelos familiares precisam constar, pois influenciam a interpretação.",
  "Depois vem a coleta, do vestígio mais frágil para o mais resistente. As manchas de sangue devem ser fotografadas quanto à forma e à distribuição, que ajudam a reconstituir a dinâmica, e coletadas com material estéril. O projétil deve ser recolhido sem contato que altere suas marcas, permitindo eventual confronto balístico. Cada item é embalado individualmente, em recipiente adequado, lacrado e identificado.",
  "Por fim, registra-se a cadeia de custódia: reconhecimento, isolamento, fixação, coleta, acondicionamento, transporte, recebimento, processamento, armazenamento e descarte, com o nome de quem teve a posse em cada momento. Esse histórico permite demonstrar que o material analisado é o mesmo encontrado no local. O laudo descreve os métodos usados e distingue o que foi constatado do que é apenas hipótese."],
 ["Coletar antes de fotografar e documentar.",
  "Esquecer o isolamento ou o registro das alterações feitas por familiares.",
  "Embalar vestígios diferentes no mesmo recipiente.",
  "Falar em cadeia de custódia sem explicar para que serve."],
 "Segue a sequência isolamento, documentação, coleta e registro.",
 "Emprega corretamente os conceitos de vestígio, contaminação e cadeia de custódia, sem inventar dispositivos.",
 "Trata especificamente do sangue, do projétil e da presença dos familiares.")

montar("pcpa-caso-prisao-cautelar", "PC-PA", "SITUACAO_PROBLEMA", "Direito Processual Penal", "Prisões cautelares",
 "Prisão em flagrante e prisão preventiva",
 "Policiais abordam um homem logo após ele subtrair, com violência, o celular de uma pessoa. Explique a espécie de prisão cabível no momento, como ela se diferencia da prisão preventiva e o que acontece depois da captura.",
 "Referência: último edital lido para Investigador e Escrivão (AOCP, 2020): resposta de 15 a 30 linhas, mínimo de 6 em 10.", 30, 15, 10,
 ["Na situação narrada, o agente acaba de cometer a subtração com violência, de modo que cabe a prisão em flagrante. Flagrante é a prisão de quem está cometendo a infração, acaba de cometê-la, é perseguido logo após ou é encontrado logo depois com objetos que façam presumir a autoria. Dispensa ordem judicial prévia: a autoridade policial e seus agentes devem efetuá-la, e qualquer pessoa pode fazê-lo.",
  "A prisão preventiva é diferente. É decretada por juiz, a requerimento ou por representação, na investigação ou no processo, e exige prova da existência do crime, indício suficiente de autoria, perigo gerado pela liberdade do investigado e fundamento concreto, como a garantia da ordem pública, a conveniência da instrução ou a aplicação da lei penal. Não se baseia apenas na gravidade abstrata do delito e só cabe quando medidas cautelares diversas da prisão forem insuficientes.",
  "Capturado o suspeito, ele é apresentado à autoridade policial, que ouve o condutor, as testemunhas e o preso, lavra o auto e entrega a nota de culpa. A prisão é comunicada ao juiz, ao Ministério Público e à família ou pessoa indicada pelo preso, que tem direito ao silêncio e à assistência de advogado ou defensor.",
  "Em audiência de custódia, o juiz examina a legalidade: relaxa a prisão ilegal, concede liberdade provisória, com ou sem cautelares, ou converte o flagrante em preventiva, desde que presentes os requisitos e haja pedido."],
 ["Dizer que o flagrante exige mandado.",
  "Afirmar que o delegado decreta a preventiva.",
  "Justificar a preventiva só pela gravidade do crime.",
  "Esquecer a audiência de custódia."],
 "Identifica o flagrante e o distingue da preventiva.",
 "Usa corretamente requisitos, competência judicial e direitos do preso, sem citar artigos de memória.",
 "Descreve as providências após a captura até a decisão do juiz.")

montar("sefazac-questao-lancamento", "SEFAZ-AC", "QUESTAO", "Direito Tributário", "Crédito tributário: lançamento e decadência",
 "Auditor: lançamento de ofício e decadência",
 "Em auditoria, constata-se que uma empresa deixou de declarar vendas tributáveis de um período. Explique o que é o lançamento, por que cabe o lançamento de ofício no caso e a diferença entre decadência e prescrição.",
 "Cargo de referência: Auditor da Receita Estadual, seleção de 2023/2024 (Cebraspe), com uma questão discursiva; extensão e escala são de treino.", 30, None, 20,
 ["O lançamento é o procedimento administrativo privativo da autoridade fiscal que verifica a ocorrência do fato gerador, determina a matéria tributável, calcula o tributo devido, identifica o sujeito passivo e, quando cabível, propõe a penalidade. Com ele se constitui o crédito tributário. A atividade é vinculada e obrigatória.",
  "Quando o contribuinte omite operações que deveria declarar, não há informação nem pagamento a homologar quanto a essa parte. Cabe, então, o lançamento de ofício, feito pela própria autoridade com base nas provas colhidas, como documentos, registros contábeis e informações de terceiros. O auto de infração deve descrever os fatos, indicar a base legal, demonstrar o cálculo e intimar o sujeito passivo para pagar ou impugnar, assegurados o contraditório e a ampla defesa.",
  "Decadência e prescrição extinguem o crédito, mas atuam em momentos distintos. A decadência é a perda do direito de o Fisco constituir o crédito pelo lançamento, por decurso do prazo legal. A prescrição é a perda do direito de cobrar judicialmente o crédito já definitivamente constituído. Por isso, antes de autuar, o auditor verifica se o período ainda pode ser alcançado e, depois de definitivo o lançamento, a Fazenda deve promover a cobrança dentro do prazo."],
 ["Confundir decadência com prescrição.",
  "Dizer que o lançamento é discricionário.",
  "Esquecer o direito de impugnação.",
  "Afirmar prazos ou marcos iniciais sem certeza."],
 "Define o lançamento e justifica o lançamento de ofício no caso de omissão.",
 "Distingue decadência de prescrição sem erro conceitual.",
 "Indica o que o auto deve conter e as garantias do contribuinte.")

montar("seducam-questao-niveis-de-leitura", "SEDUC-AM", "SITUACAO_PROBLEMA", "Conhecimentos pedagógicos", "Alfabetização e leitura",
 "Turma com níveis de leitura muito diferentes",
 "Em uma turma do ensino fundamental, alguns estudantes leem com autonomia, outros decifram com dificuldade e alguns ainda não leem. Como professor, indique causas prováveis, ações em sala, o apoio da equipe escolar e a forma de acompanhar os resultados.",
 "Referência: Edital 01/2018 (Instituto Acesso), professor: texto de 20 a 30 linhas, nota mínima 50 (escala de 100).", 30, 20, 100,
 ["Diferenças de leitura em uma mesma turma são comuns e não devem ser entendidas como incapacidade. Podem resultar de alfabetização interrompida, faltas frequentes, pouco contato com livros em casa, mudanças de escola, dificuldades de visão ou audição ainda não identificadas ou necessidades educacionais específicas. O primeiro passo é um diagnóstico, com leitura individual, escrita espontânea e conversa sobre o que foi lido, registrando o que cada estudante já sabe.",
  "Com base nele, o planejamento deve manter um objetivo comum e variar o caminho. Em momentos coletivos, o professor lê em voz alta, discute o texto e valoriza a participação oral de todos. Em grupos flexíveis, propõe tarefas graduadas: relação entre sons e letras para quem ainda não lê; fluência, com releitura de textos curtos, para quem decifra; e interpretação e produção para quem lê com autonomia. A formação de duplas produtivas favorece a cooperação, desde que os grupos mudem e ninguém receba um rótulo permanente.",
  "O apoio da equipe é indispensável. A coordenação pode organizar tempos de reforço e planejamento conjunto; o atendimento especializado deve ser acionado quando houver sinais de necessidade específica; e a família precisa ser informada dos avanços e orientada sobre formas simples de incentivar a leitura, sem culpabilização. Faltas repetidas exigem busca ativa e articulação com a rede de proteção.",
  "O acompanhamento deve ser contínuo. Um registro por estudante, com metas de curto prazo, permite verificar a cada quinzena o reconhecimento de palavras, a fluência e a compreensão. Se a estratégia não produz avanço, o professor revê o material, o agrupamento ou o tempo dedicado. Assim, a avaliação orienta o ensino, em vez de apenas classificar os alunos."],
 ["Culpar o aluno ou a família pelo problema.",
  "Separar definitivamente a turma em \"fortes\" e \"fracos\".",
  "Propor reforço genérico, sem diagnóstico nem acompanhamento.",
  "Ignorar o apoio da coordenação e do atendimento especializado."],
 "Parte de um diagnóstico e apresenta causas plausíveis.",
 "Usa conceitos pedagógicos com propriedade (avaliação formativa, fluência, agrupamentos flexíveis).",
 "Cobre ações em sala, apoio da equipe e acompanhamento com indicadores.")

montar("seducpa-caso-infrequencia", "SEDUC-PA", "SITUACAO_PROBLEMA", "Conhecimentos pedagógicos", "Infrequência e permanência escolar",
 "Estudante com faltas frequentes",
 "Um estudante do ensino médio passou a faltar várias vezes por semana e deixou de entregar atividades. Indique como investigar as causas, o que o professor e a escola devem fazer e como acompanhar o caso.",
 "Referência: Edital 001/2026 (FGV): situações-problema de 15 a 30 linhas, nota mínima 5 em 10.", 30, 15, 10,
 ["A infrequência repetida é sinal de alerta para o abandono e precisa de resposta antes que o vínculo se rompa. O professor deve registrar as faltas e conversar com o estudante de forma reservada e acolhedora, sem expô-lo, procurando entender o que mudou. Entre as causas possíveis estão trabalho, cuidado de familiares, transporte, gravidez, violência, adoecimento, dificuldades de aprendizagem e falta de sentido na escola.",
  "Em seguida, a situação deve ser levada à coordenação, que faz contato com a família e articula a busca ativa. Conforme a causa, podem ser acionados a assistência social, os serviços de saúde e o Conselho Tutelar, sobretudo quando houver violação de direitos ou faltas reiteradas sem solução. A escola não deve tratar o caso apenas com punição.",
  "Em sala, o professor pode propor um plano de retomada, com prioridades claras, atividades possíveis de realizar, tutoria de colegas e devolutivas frequentes. Relacionar os conteúdos à realidade e aos projetos do estudante ajuda a recuperar o interesse. A equipe pode ainda ajustar prazos e oferecer apoio para recompor as aprendizagens, sem rebaixar as expectativas.",
  "O acompanhamento precisa de responsáveis e prazos: verificar semanalmente a frequência e as entregas, registrar os contatos e rever o plano em reunião pedagógica. O sucesso se mede pela permanência e pela aprendizagem, e não apenas pela presença formal."],
 ["Propor somente advertência ou reprovação.",
  "Expor o estudante diante da turma.",
  "Agir sozinho, sem coordenação, família e rede de proteção.",
  "Não dizer como o caso será acompanhado."],
 "Levanta causas plausíveis e reconhece o risco de abandono.",
 "Indica corretamente os atores (coordenação, família, rede de proteção, Conselho Tutelar) e seus papéis.",
 "Apresenta plano de retomada e acompanhamento com prazos.")

montar("creaam-caso-obra-irregular", "CREA-AM", "SITUACAO_PROBLEMA", "Sistema Confea/Crea", "Fiscalização profissional",
 "Estudo de caso: obra sem placa e sem ART",
 "Em fiscalização, o agente encontra uma obra em andamento, sem placa, sem Anotação de Responsabilidade Técnica (ART) apresentada e conduzida por um mestre de obras que diz não haver engenheiro. Aponte os fatos relevantes, as providências do fiscal e o direito de defesa.",
 "Referência: contrato com o Instituto Access (2026), que cita estudo de caso para nível superior; o edital não saiu, então extensão e escala são de treino.", 20, None, 20,
 ["O caso reúne indícios de exercício irregular: obra em andamento, ausência de placa, falta de ART apresentada e declaração de que não há profissional habilitado. A ART é o registro que identifica o responsável técnico pelo serviço.",
  "Antes de concluir, o fiscal deve verificar os fatos: identificar o proprietário e o executor, consultar se há ART registrada para o endereço, descrever o estágio da obra, fotografar e colher declarações. A declaração do mestre de obras é indício, e não dispensa a conferência nos sistemas do conselho.",
  "Confirmada a irregularidade, lavra relatório e notificação ou auto de infração conforme o procedimento do Sistema Confea/Crea, com descrição clara do fato, da norma infringida, do responsável, do local e da data, indicando como regularizar e o prazo. Havendo risco aparente à segurança, comunica o órgão competente, como a Defesa Civil ou o município.",
  "Ao autuado deve ser assegurado o contraditório e a ampla defesa, com ciência regular, prazo para se manifestar, decisão motivada e possibilidade de recurso. A regularização posterior deve ser registrada, sem presumir que apaga a infração."],
 ["Aplicar sanção sem verificar se há ART registrada.",
  "Embargar ou interditar a obra como se fosse competência automática do fiscal do conselho.",
  "Esquecer o direito de defesa e a motivação.",
  "Citar número de resolução ou artigo sem certeza."],
 "Identifica os indícios de irregularidade e o papel da ART.",
 "Trata corretamente de autuação, competência e defesa, sem inventar dispositivos.",
 "Propõe verificação, registro, orientação para regularizar e comunicação do risco.")

# valida
fora = []
for t in T:
    s = sum(c["pontosMax"] for c in t["criterios"])
    assert s == t["pontuacaoMaxima"], (t["codigo"], s)
    n = linhas(t["respostaModelo"])
    minimo = t.get("linhasMinimas")
    print(t["codigo"], "modelo:", n, "linhas")
    if n > t["limiteLinhas"] or (minimo and n < minimo):
        fora.append((t["codigo"], n, minimo, t["limiteLinhas"]))
assert not fora, f"modelos fora da faixa (tema, linhas, mínimo, limite): {fora}"
destino = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "..", "backend", "src", "main", "resources", "seed-discursiva.json")
with open(destino, "w", encoding="utf-8") as f:
    json.dump(T, f, ensure_ascii=False, indent=1)
    f.write("\n")
