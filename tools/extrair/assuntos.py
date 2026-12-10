"""Assunto por palavra-chave para os lotes da OAB e de professor (usado por oab-filtrar.py e docencia-montar.py).

A primeira regra que casa vence, então as específicas vêm antes das amplas. Sem regra: o nome genérico que o
banco já usa para a matéria (GENERICO) ou o próprio nome dela.
"""
import re

GENERICO = {'Direito da Criança e do Adolescente': 'ECA', 'Direito do Consumidor': 'Código de Defesa do Consumidor',
            'Direito Processual do Trabalho': 'Processo do trabalho', 'Conhecimentos Pedagógicos': 'Didática',
            'Direito Constitucional': 'Direitos e garantias fundamentais', 'Direito Administrativo': 'Organização administrativa',
            'Direito Penal': 'Teoria do crime', 'Direito Processual Penal': 'Competência, procedimentos e recursos',
            'Legislação Educacional': 'LDB — organização da educação', 'Língua Portuguesa': 'Interpretação de texto',
            'Raciocínio Lógico-Matemático': 'Problemas aritméticos'}

REGRAS = {
    'Filosofia': [
        ('Filosofia do Direito', r'\bDireito\b|jurídic|jurist|jusnatural|positivis[mt]|norma|legislad|\bleis?\b|justiça|Kelsen|Hart\b|Dworkin|Bobbio|Reale|Ihering|Radbruch|Alexy|Beccaria'),
        ('Lógica', r'silogis|proposiç|falácia|argumento (válido|dedutivo|indutivo)|premissa|lógica (clássica|formal)'),
        ('Estética', r'estétic|obra de arte|indústria cultural|\barte\b|\bbelo\b'),
        ('Filosofia política', r'contrato social|estado de natureza|soberan|Hobbes|Rousseau|Maquiavel|Arendt|democracia|poder político|Foucault|Marx|biopoder|cidadania'),
        ('Filosofia da ciência', r'Kuhn|Popper|falseab|paradigma|método científico|ciência normal|positivismo lógico|Bacon|técnica'),
        ('Teoria do conhecimento', r'conhecimento|Descartes|Hume|Locke|empiris|racionalis|cétic|ceticis|crítica da razão pura|fenomen'),
        ('Ética', r'étic|moral|virtude|felicidade|utilitaris|imperativo categórico|estoic|epicur|dever|bem-estar'),
        ('História da Filosofia', r'.')],
    'Direito Constitucional': [
        ('Controle de constitucionalidade', r'\bADI\b|\bADC\b|\bADPF\b|\bADO\b|inconstitucionalidade|controle (concentrado|difuso|de constitucionalidade|abstrato)|cláusula de reserva de plenário|súmula vinculante|reclamação'),
        ('Remédios constitucionais', r'mandado de (segurança|injunção)|habeas|ação popular'),
        ('Processo legislativo', r'projeto de lei|emenda (à|constitucional)|emendas|medida provisória|processo legislativo|sanç|veto|iniciativa|lei (complementar|delegada)|cláusula pétrea'),
        ('Poder Legislativo', r'Comissão Parlamentar|\bCPI\b|deputad|senador|Câmara|Senado|Congresso|Assembleia Legislativa|parlamentar|Tribunal de Contas|vereador'),
        ('Organização do Estado', r'intervenção|compet[êe]ncia (privativa|legislativa|concorrente|comum|material|para legislar)|Município|Estado-membro|Território|federativ|criação de|desmembra|região metropolitana'),
        ('Poder Executivo', r'Presidente da República|crime de responsabilidade|impeachment|Ministro de Estado|Governador|Conselho da República'),
        ('Poder Judiciário e funções essenciais', r'Supremo|Superior Tribunal|Conselho Nacional de Justiça|\bCNJ\b|magistra|\bjuiz|Ministério Público|Defensoria|Advocacia|precatór'),
        ('Segurança pública', r'polícia|segurança pública|estado de (defesa|sítio)|Forças Armadas'),
        ('Direitos políticos e nacionalidade', r'nacionalidade|naturaliz|brasileiro nato|partidos? polític|elegib|eleiç|voto|plebiscit|referend'),
        ('Ordem social e econômica', r'saúde|educação|cultur|indígen|índio|meio ambiente|ordem econômica|família|idoso|seguridade|comunicação social|assistência social|quilomb|desporto'),
        ('Direitos sociais', r'direitos? socia|sindica|greve|trabalhador'),
        ('Teoria da Constituição', r'poder constituinte|eficácia (plena|contida|limitada)|neoconstitucional|recepç|classific|interpretação|hermenêut|mutação|rígida|preâmbulo|Constituição de'),
        ('Administração pública na Constituição', r'servidor|cargo público|concurso público|administração pública')],
    'Direitos Humanos': [
        ('Sistema interamericano', r'Interamerican|São José|Pacto de San|\bOEA\b|Americana'),
        ('Sistema global', r'Nações Unidas|\bONU\b|Declaração Universal|Pacto Internacional|Conselho de Direitos Humanos|Tribunal Penal Internacional|Convenção'),
        ('Grupos vulneráveis', r'deficiência|indígena|quilombola|idos[oa]|mulher|refugiad|migra|racial|raça|negr|LGBT|gênero|criança|tortura|trabalho escravo|crença|relig'),
        ],
    'Direito Eleitoral': [
        ('Inelegibilidade e registro de candidatura', r'inelegib|elegib|registro (de|da) candidat|desincompatib|convenç'),
        ('Propaganda eleitoral', r'propaganda|impulsion|rede social|comício|outdoor'),
        ('Partidos políticos', r'partid|federaç|fidelidade|coligaç'),
        ('Ações e crimes eleitorais', r'\bAIJE\b|\bAIME\b|ação|crime|captação|abuso|recurso'), ],
    'Direito Financeiro': [
        ('Lei de Responsabilidade Fiscal', r'Responsabilidade Fiscal|\bLRF\b|despesa (total )?com pessoal|renúncia de receita|operaç(ão|ões) de crédito'),
        ('Orçamento público', r'orçament|\bLOA\b|\bLDO\b|plano plurianual|\bPPA\b|crédito (adicional|especial|suplementar|extraordin)'),
        ('Precatórios', r'precat[óo]ri'), ],
    'Direito Tributário': [
        ('Imunidades e isenções', r'imun|isenç|isent'),
        ('Limitações ao poder de tributar', r'anterioridade|princípio|legalidade|irretroat|confisco|noventa|exercício financeiro|majora|aument'),
        ('Execução fiscal e processo tributário', r'execução fiscal|certidão|embargos|ação (anulatória|declaratória|de repetição|de consignação|cautelar)|mandado de segurança|processo administrativo fiscal|repetição|restitui|exceção de pré'),
        ('Responsabilidade tributária', r'responsab|sucess|solid[áa]ri|sócio|administrador|substitui'),
        ('Crédito tributário', r'lançamento|decad|prescri|parcelament|moratória|suspens|extinç|crédito tributário|compensaç|remissão|anistia|denúncia espontânea|homologa'),
        ('Impostos em espécie', r'\bIPTU\b|\bICMS\b|\bISS\b|\bIPVA\b|\bITR\b|\bITBI\b|\bITCMD\b|\bIPI\b|\bIOF\b|Imposto|\bIR(PF|PJ)?\b'),
        ('Espécies tributárias', r'taxa|contribuiç|empréstimo compulsório|tributo'), ],
    'Direito Administrativo': [
        ('Improbidade administrativa', r'improbidade'),
        ('Responsabilidade civil do Estado', r'indeniza|responsabilidade (civil|objetiva|subjetiva|do Estado)|regresso|\bdanos?\b'),
        ('Bens públicos e intervenção na propriedade', r'desapropri|tombament|servidão|requisição|limitaç(ão|ões) administrativa|bem público|bens públicos|ocupação temporária|expropria|uso de bem|imóvel'),
        ('Licitações e contratos', r'licita|contrato administrativo|pregão|inexigib|concorrência|contratad'),
        ('Serviços públicos', r'concess|permiss|parceria público|serviço público|serviços públicos|\bPPP\b|usuári|consórcio'),
        ('Agentes públicos', r'servidor|cargo|concurso|aposentad|remunera|estabilidade|empregado público|demiss|nomea|agente público'),
        ('Processo administrativo', r'processo administrativo|recurso administrativo|9\.784|contraditório'),
        ('Poderes administrativos', r'poder de polícia|poder (disciplinar|hierárquico|regulamentar|normativo)|delega|avoca|multa|interdi'),
        ('Atos administrativos', r'ato administrativo|atos administrativos|revoga|anula|convalid|discricion|motiv|autotutela|licença|alvará'),
        ('Organização administrativa', r'autarquia|fundação|empresa pública|sociedade de economia|agência|organizaç(ão|ões) social|OSCIP|terceiro setor|entidade'),
        ('Controle da administração', r'controle|Tribunal de Contas|acesso à informação|transparência'), ],
    'Direito Ambiental': [
        ('Licenciamento e política ambiental', r'licenci|impacto ambiental|\bEIA\b|\bCONAMA\b|\bSISNAMA\b|audiência pública'),
        ('Unidades de conservação', r'unidades? de conservação|parque|reserva (biológica|extrativista|particular)|estação ecológica|\bAPA\b|\bSNUC\b'),
        ('Código Florestal', r'florest|preservação permanente|\bAPP\b|reserva legal|vegetação|Mata Atlântica|Amazônia'),
        ('Responsabilidade ambiental', r'responsab|dano|infração|crime|multa|repara|poluid|sanç'),
        ('Recursos hídricos e saneamento', r'hídric|outorga|\bágua|saneamento|resíduos|esgot'),
        ('Competências ambientais', r'competência|legislar|Município'), ],
    'Direito Civil': [
        ('Sucessões', r'testament|herdeir|herança|falec|inventár|sucess|legat|legítima|meeir|morreu|morte de'),
        ('Família', r'casament|casad[oa]s?\b|regime de bens|comunhão|separação|divórci|união estável|alimentos|paternidade|filiação|guarda|curatela|tutela\b|bem de família|parentesco|noiv'),
        ('Direitos reais', r'usucapi|posse|possuidor|propriedade|servidão|usufrut|hipoteca|penhor|superfície|condomín|condômin|vizinh|prédio|esbulh|anticrese|laje|benfeitoria|tesouro|muro'),
        ('Contratos', r'contrat|compra e venda|doaç|doou|locaç|locador|aluguel|alug|mútuo|comodato|empreita|fiança|fiador|mandato|mandatári|depósito|transporte|segur|evicç|vício redibit|empresta|vendeu|venda|preliminar'),
        ('Responsabilidade civil', r'indeniza|dano|responsab|ilícito|acidente|culpa|reparaç|ofens'),
        ('Obrigações', r'obrigaç|devedor|credor|dívida|pagament|novação|mora\b|cláusula penal|solidár|cessão|assunção|compensaç|quitaç|arras'),
        ('Negócio jurídico e prescrição', r'negócio jurídico|coação|dolo|erro|lesão|estado de perigo|simulaç|fraude contra|prescri|decad|condição|encargo|termo'),
        ('Pessoas e direitos da personalidade', r'capaz|capacidade|personalidade|ausen|domicílio|pessoa jurídica|fundação|associaç|imagem|nome|nascituro|emancip|corpo|comoriência'), ],
    'Direito da Criança e do Adolescente': [
        ('ECA — ato infracional e medidas socioeducativas', r'infracional|socioeducativ|internaç|semiliberdade|liberdade assistida|remissão|prestação de serviços'),
        ('ECA — família e adoção', r'adoç|adota|tutela|guarda|família|poder familiar|acolh|\bpais\b|genitor|paternidade'),
        ('ECA — viagem, acesso e prevenção', r'viaj|viagem|espetácul|classificação|bebida|hosped|evento|boate|hotel'),
        ('ECA — Conselho Tutelar e medidas de proteção', r'Conselho|medidas? (de proteção|protetiva)|entidade|fiscaliz'), ],
    'Direito do Consumidor': [
        ('CDC — vício do produto e do serviço', r'vício|defeituos|garantia|conserto|assistência técnica|prazo decadencial|decad'),
        ('CDC — responsabilidade pelo fato do produto', r'acidente|fato do (produto|serviço)|lesões|risco|segurança|prescri|danos (físicos|à saúde)|ferid|explo'),
        ('CDC — práticas comerciais e publicidade', r'publicidade|propagand|oferta|abusiv|anúnci|cobrança|cadastro|venda casada|orçamento|amostra|banco de dados|negativa'),
        ('CDC — proteção contratual', r'contrat|cláusula|arrepend|adesão|plano de saúde|consórcio|financiament'),
        ('CDC — relação de consumo e defesa em juízo', r'relação de consumo|consumidor(a)? (por equiparação|final)|destinatári|ação (coletiva|civil)|inversão do ônus|desconsidera|foro|Ministério Público|associaç'), ],
    'Direito Empresarial': [
        ('Títulos de crédito', r'cheque|nota promiss|duplicata|letra de câmbio|endoss|aval|títulos? de crédito|cédula|protesto|warrant'),
        ('Falência e recuperação', r'falência|falid|recuperaç|massa'),
        ('Sociedades', r'sociedade|sóci[oa]|acionist|companhia|ações|quota|cota|assembleia|administrador|S\.A|S/A'),
        ('Propriedade industrial', r'marca|patente|invenç|desenho industrial|\bINPI\b|modelo de utilidade'),
        ('Contratos empresariais', r'contrato|franquia|representação comercial|comissão|arrendamento|fomento|factoring|fiduciári|agência|locaç'),
        ('Empresário e estabelecimento', r'empresári|estabelecimento|trespasse|registro|Junta|nome empresarial|microempre|escritura'), ],
    'Direito Processual Civil': [
        ('Tutela provisória', r'tutela (provisória|antecipada|de urgência|da evidência|de evidência|cautelar)|liminar'),
        ('Recursos e precedentes', r'recurso|apela|agravo|embargos de declaração|embargos de divergência|precedente|repetitiv|reclamação|IRDR|assunção de competência|acórdão|rescisória'),
        ('Execução e cumprimento de sentença', r'execu|cumprimento de sentença|penhora|impugnação ao cumprimento|embargos à|título (executivo|extrajudicial|judicial)|arremat'),
        ('Procedimentos especiais', r'ação monitória|inventário|possessóri|reintegração|consignação|ação civil pública|mandado de segurança|ação popular|Juizado|embargos de terceiro|usucapião|alimentos|divórcio|interdição|arbitra|família|coletiv|demarcaç|dissolução'),
        ('Competência', r'competên|foro|conexão|prevenção|Justiça Federal|incompet'),
        ('Partes, litisconsórcio e intervenção de terceiros', r'litiscons|denunciação|chamamento|assist[êe]n|intervenção|amicus|desconsideração|gratuidade|advogad|honorári|substituição processual|legitimi|curador'),
        ('Provas e sentença', r'prova|perícia|perito|testemunh|depoimento|sentença|coisa julgada|julgamento antecipado|documento|confiss|audiência de instrução'),
        ('Petição inicial, citação e resposta', r'petição inicial|contesta|reconven|citaç|cita(d|r)|revel|conciliaç|mediação|emenda|desist|indefer|pedido'),
        ('Atos e prazos processuais', r'prazo|intima|negócio jurídico processual|ato processual|nulidade|suspens|suspei|impediment'), ],
    'Direito Penal': [
        ('Crimes contra a dignidade sexual', r'estupr|libidinos|assédio sexual|importunação|violação sexual|prostitui'),
        ('Crimes contra a Administração Pública', r'peculat|concussão|corrup|prevaric|desacat|resistência|desobed|contraband|descaminho|funcionário público|denunciação caluniosa|falso testemunho|favorecimento|advocacia administrativa|fraude processual|exercício arbitrário|comunicação falsa'),
        ('Penas e extinção da punibilidade', r'prescri|dosimetria|pena-base|reincid|agravante|atenuante|regime|substituição|restritiv|perdão|decadência|extinção da punib|multa|indulto|medida de segurança|aplicação da pena|sursis|suspensão condicional|maus antecedentes|confissão'),
        ('Crimes contra a fé pública', r'falsific|falsidade|documento falso|moeda|falsa identidade'),
        ('Aplicação da lei penal', r'abolitio|lei penal|retroat|extraterritor|territorialid|lugar do crime|tempo do crime|lei nova|lei posterior|continuidade típico|especialidade|consunção|insignificância|lei (excepcional|temporária)'),
        ('Excludentes e culpabilidade', r'legítima defesa|estado de necessidade|estrito|exercício regular|coação|obediência|inimput|imputab|embriag|excludente|erro de proibição|culpabilidade|semi-imput|doença mental'),
        ('Concurso de pessoas e de crimes', r'concurso (de|formal|material)|crime continuado|continuidade delitiva|partícip|participa|coautor|autoria|concurso'),
        ('Teoria do crime', r'tentativa|tentad|desistência|arrependimento|crime impossível|erro|nexo|causa(lidade)?\b|dolo eventual|culpa consciente|omiss|garantidor|preterdol|consuma(ção|do)'),
        ('Crimes contra o patrimônio', r'furt|roub|estelionat|extors|apropriação indébita|recepta|subtra|patrimôn|dano'),
        ('Crimes contra a pessoa', r'homicíd|lesão|lesões|aborto|calúnia|difama|injúria|honra|ameaça|sequestr|cárcere|constrangimento|abandono|infanticíd|matar|morte|perigo'),
        ],
    'Direito Processual Penal': [
        ('Recursos, revisão e habeas corpus', r'recurso|apela|agravo|embargos|revisão criminal|habeas corpus|carta testemunhável|reformatio'),
        ('Tribunal do Júri', r'júri|pronúncia|impronúncia|plenário|jurad'),
        ('Prisões e medidas cautelares', r'prisão (em flagrante|preventiva|temporária|domiciliar)|flagrante|cautelar|fiança|liberdade provisória|relaxament'),
        ('Competência', r'competên|foro|conexão|continência|Justiça Federal|local do crime'),
        ('Provas', r'prova|perícia|testemunh|interrogat|reconhecimento|busca e apreensão|interceptaç|exame de corpo|confissão|acareaç|ilícit'),
        ('Inquérito policial', r'inquérito|indici|investiga|autoridade policial|delegad'),
        ('Ação penal', r'ação penal|queixa|denúncia|representação|ofendid|renúncia|perempção|ação privada|assistente'),
        ('Competência, procedimentos e recursos', r'cita(ção|d)|procedimento|resposta à acusação|audiência|sentença|absolv|nulidade|Juizado|emendatio|mutatio|questão prejudicial|sequestro|restituição'), ],
    'Direito Previdenciário': [('Benefícios do RGPS', r'aposentad|auxílio|pensão|salário-maternidade|benefício|\bBPC\b|LOAS'),
                              ('Segurados e custeio', r'segurad|contribu|carência|custeio|qualidade')],
    'Direito do Trabalho': [
        ('Direito coletivo do trabalho', r'sindica|greve|norma coletiva|convenção coletiva|acordo coletivo|dissídio|\bCIPA\b|\bCCT\b|\bACT\b'),
        ('Extinção do contrato e estabilidade', r'justa causa|dispensa|aviso prévio|verbas rescis|rescis|estabilidade|garantia (de|no) emprego|pedido de demissão|gestante|despedid|demiti|\bFGTS\b|extinção'),
        ('Jornada, intervalos e férias', r'jornada|hora(s)? extra|intervalo|férias|noturn|banco de horas|sobreaviso|compensação|repouso|feriado|turno|horário'),
        ('Remuneração e salário', r'salári|remunera|gratifica|comiss|equipara|gorjet|prêmio|insalubr|periculos|adicional|ajuda de custo|diárias|desconto|vale'),
        ('Relação e contrato de trabalho', r'vínculo|contrato|terceiriza|doméstic|aprendiz|estagi|autônom|grupo econômico|sucess|transfer|intermitente|teletrabalho|empregador|suspens|interrup'), ],
    'Direito Processual do Trabalho': [
        ('Recursos trabalhistas', r'recurso|agravo|embargos de declaração|depósito recursal|acórdão'),
        ('Execução trabalhista', r'execu|penhora|embargos|liquidaç|bens|leilão|arremat'),
        ('Audiência e provas', r'audiência|testemunh|prova|perícia|perito|preposto|depoimento|revel|confiss|arquiv'),
        ('Competência e dissídios', r'competên|dissídio|mandado de segurança|ação (rescisória|de cumprimento|civil pública)|rescisória|homologação'),
        ('Partes, petição e atos processuais', r'petição|reclamação|custas|honorári|advogad|notifica|prazo|jus postulandi|procurador|sumaríssimo|contest|reconven|exceção|acordo'), ],
    # ----- cadernos de professor -----
    'Conhecimentos Pedagógicos': [
        ('Educação especial e inclusiva', r'deficiência|inclus|autis|\bTEA\b|Libras|surd|braille|atendimento educacional especializado|\bAEE\b|altas habilidades|dislexia|acessib|público-alvo da educação especial|tecnologia assistiva'),
        ('Avaliação da aprendizagem', r'avalia[çt]|avaliativ|rubrica|portfólio|\bSAEB\b|\bIDEB\b|instrumentos de avaliação|feedback'),
        ('Teorias da aprendizagem', r'Vygotsky|Vigotski|Piaget|Wallon|Ausubel|Skinner|Bruner|zona de desenvolvimento|behavior|construtivis|aprendizagem significativa|desenvolvimento cognitivo|sociointera'),
        ('Gestão escolar e projeto pedagógico', r'projeto político|\bPPP\b|gestão (democrática|escolar|participativa)|conselho (escolar|de classe)|colegiado|supervis|diretor|coordena'),
        ('Currículo e BNCC', r'BNCC|Base Nacional|currícul|curricular|competências gerais|itinerár|interdisciplin|transversa'),
        ('Tendências pedagógicas', r'tendência|pedagogia (tradicional|liberal|libertadora|histórico|tecnicista|nova|renovada)|Paulo Freire|Freire|Saviani|Escola Nova|Dewey|Libâneo|Montessori'),
        ('Metodologias ativas e tecnologias', r'metodologias? ativa|sala de aula invertida|gamifica|aprendizagem baseada|tecnologi|digital|projetos|rotação|inteligência artificial'),
        ('Convivência escolar e diversidade', r'bullying|conflito|violência|racis|étnic|diversidade|indígena|gênero|famíl|evasão'),
        ('Planejamento de ensino', r'planej|plano de aula|sequência didática|objetivos de aprendizagem'), ],
    'Legislação Educacional': [
        ('ECA na escola', r'8\.069|Estatuto da Criança|\bECA\b'),
        ('Educação inclusiva', r'13\.146|deficiência|inclusiv|Educação Especial'),
        ('Plano Nacional de Educação', r'13\.005|Plano Nacional de Educação|\bPNE\b'),
        ('Fundeb e financiamento', r'FUNDEB|financiament'),
        ('Diretrizes e BNCC', r'BNCC|Base Nacional|Diretrizes Curriculares|Resolução CN|currícul'),
        ('Educação na Constituição Federal', r'Constituição'),
        ('LDB — profissionais da educação', r'profissionais da educação|docente[s]? incumb|formação de docentes'),
        ('LDB — gestão democrática', r'gestão democrática|Conselhos? Escolar'),
        ('LDB — educação básica', r'educação básica|ensino médio|ensino fundamental|educação infantil|9\.394|LDB'), ],
    'Sociologia': [
        ('Sociologia clássica', r'Durkheim|Weber|Marx|Comte|fato social|anomia|ação social|mais-valia|solidariedade (mecânica|orgânica)'),
        ('Cultura e identidade', r'cultura|identidade|etnocentr|relativismo|antropolog|Geertz|Lévi-Strauss|indígena|patrimônio'),
        ('Desigualdade, raça e gênero', r'racis|raça|racial|gênero|femin|mulher|desigualdad|classe|estratifica|mobilidade|negr|interseccional'),
        ('Trabalho e globalização', r'trabalh|taylor|fordis|toyotis|globaliza|neoliberal|uberiza|capitalis|consumo'),
        ('Política, Estado e cidadania', r'Estado|democra|política|poder|cidadan|movimentos? socia|direitos|partido|violência'),
        ('Ensino de Sociologia', r'BNCC|estudantes|professor|aula')],
    'História': [
        ('Ensino de História e historiografia', r'historiogr|BNCC|professor|fonte histórica|fontes|historiador|memória|tempo histórico|patrimônio|livro didático'),
        ('Brasil República', r'Vargas|ditadura|golpe|República Velha|Primeira República|tenentis|Estado Novo|redemocratiza|AI-5|Juscelino|Jango|Goulart|Canudos|coronelis|Constituinte|1964|Constituição de 19|abertura política|cangaço|Contestado'),
        ('Brasil Império', r'Império do Brasil|Imperial|Pedro I|Regência|regencia|Abolição|abolicion|Paraguai|1824|Segundo Reinado|Independência do Brasil|Lei de Terras|Cabanagem|Farroupilha|Malês'),
        ('Brasil Colônia', r'colônia|colonial|jesuíta|capitania|bandeirant|Inconfidência|Quilombo|Palmares|engenho|Tratado de Tordesilhas|América portuguesa|quilombo|escravid|escraviz|tráfico|Tupi'),
        ('Antiguidade e Idade Média', r'Grécia|greg[oa]|Roma\b|roman[oa]|feudal|medieval|Idade Média|Egito|Mesopotâmia|Antiguidade|Atenas|Esparta|Bizan|Islã|Cruzadas|cristianismo|pré-história|paleol|neolít'),
        ('Idade Moderna', r'Renascimento|Reforma Protestante|absolutis|mercantilis|Iluminis|navegaç|Revolução (Francesa|Inglesa|Gloriosa)|Lutero|Antigo Regime|Moderna'),
        ('História da América e da África', r'\bÁfrica|african|incas|astecas|maias|América (espanhola|Latina)|Cuba|México|Haiti|Angola|apartheid|Argentina|Estados Unidos|pan-african'),
        ('Idade Contemporânea', r'Revolução Industrial|Guerra|nazis|fascis|Napole|Holocausto|imperialis|soviét|Russa|socialis|século X[IX]|totalitar'), ],
    'Geografia': [
        ('Ensino de Geografia', r'BNCC|professor|estudantes|aula'),
        ('Cartografia e geotecnologias', r'cartogr|escala (gráfica|numérica|cartog)|projeç(ão|ões) (cartog|cil[íi]nd|azim)|mapa|satélite|\bSIG\b|geoprocess|fuso|coordenad|latitude'),
        ('Geomorfologia e geologia', r'relevo|rocha|erosão|placas|tectôn|solo|intemper|bacia sedimentar|geomorf|vulc|geológ'),
        ('Clima, hidrografia e vegetação', r'clima|bioma|massa[s]? de ar|chuva|hidrogr|\brio(s)?\b|vegetaç|cerrado|caatinga|floresta|El Niño|temperatura|desmat|ambient'),
        ('Geopolítica e globalização', r'globaliz|geopolít|bloco|território|fronteira|migra|refugiad|conflito|China|ONU|Milton Santos|BRICS|Mercosul|União Europeia'),
        ('População e espaço urbano', r'popula|demogr|urban|cidade|metrópol|rede urbana|favel|moradia'),
        ('Espaço agrário e economia', r'agrári|agr[íi]col|agroneg|rural|campo|indústria|industrial|energia|transport|econom|comércio|minera'),
        ('Pensamento geográfico', r'conceito|lugar|paisagem|região|Ratzel|La Blache|geógraf')],
    'Física': [
        ('Ensino de Física', r'BNCC|\bprofessor|sala de aula'),
        ('Eletromagnetismo', r'elétric|campo magnét|magnét|corrente|resist[êe]nci|resistor|carga|tensão de|capacitor|circuito|\bohm|eletr[oô]|indução|bobina|voltagem'),
        ('Óptica e ondas', r'onda|luz|lente|espelho|refra[çt]|reflex|som\b|sonor|frequência|interferência|difraç|Doppler'),
        ('Termodinâmica', r'calor|temperatura|térmic|gás|termod|entropia|dilata|fusão|Carnot|calorimet'),
        ('Física moderna', r'relativ|quânt|fóton|fotoelétr|nuclear|radioativ|Einstein|Planck|átomo|Bohr|buraco negro|partículas elementares|decaimento'),
        ('Hidrostática e gravitação', r'fluido|press[ãa]o|empuxo|Arquimedes|Pascal|densidade|gravita|Kepler|órbita|planeta|satélite|líquido'),
        ('Mecânica', r'.')],
    'Química': [
        ('Ensino de Química', r'BNCC|\bprofessor|sala de aula'),
        ('Química orgânica', r'orgânicos? (é|são|form)|funç(ão|ões) orgânica|química orgânica|hidrocarbon|isomer|isômer|éster|álcool|aldeíd|cetona|polímer|benzen|amina|amida|alcano|alceno|enzim'),
        ('Eletroquímica', r'eletrólis|pilha|redox|oxida|reduç|eletroquím|ânodo|cátodo|bateria|corros'),
        ('Equilíbrio, ácidos e bases', r'equilíbrio|\bpH\b|ácid|\bbase\b|tampão|hidrólise|Kps|solubilidade'),
        ('Termoquímica e cinética', r'entalp|calor|exot[ée]rm|endot[ée]rm|cinétic|velocidade da reação|catalis|energia de ativação|combust'),
        ('Estequiometria e soluções', r'estequio|\bmol\b|massa molar|concentra|soluç|mol/L|diluiç|rendimento|titula'),
        ('Estrutura atômica e ligações', r'átomo|atômic|elétron|tabela periódica|ligaç(ão|ões)|eletronegat|isótop|radioat|geometria molecular|orbital|próton|intermolecular|íon|metais'),
        ('Química ambiental', r'ambient|atmosfer|efeito estufa|chuva|poluen|água'), ],
    'Biologia': [
        ('Ensino de Biologia', r'BNCC|\bprofessor|sala de aula'),
        ('Genética e biotecnologia', r'gene\b|genes|genét|alelo|cromossom|\bDNA\b|\bRNA\b|hereditár|fenótipo|genótipo|transgên|CRISPR|Mendel|heredogr|clonag|mutaç'),
        ('Evolução', r'evolu|Darwin|Lamarck|seleção natural|especiaç|adaptaç|ancestral|fóssi|filogen'),
        ('Saúde e microbiologia', r'vírus|bactéri|vacin|doença|parasit|protozoár|infecç|antibiót|dengue|imun|epidem'),
        ('Ecologia', r'ecolog|ecossist|cadeia alimentar|bioma|popula|predad|sucessão|nicho|biodivers|ambient|trófic|comunidade|simbio|espécies? invasora|poluiç'),
        ('Citologia e bioquímica', r'célul|celular|mitos|meios|mitoc|organel|membrana|proteín|enzim|fotossínt|respiração|metabol|lipíd|ATP|carboidrat'),
        ('Botânica', r'plant|flor\b|raiz|caule|folha|semente|angiosp|gimnosp|xilema|briófit|pteridóf'),
        ('Fisiologia humana', r'sangu|hormôn|coraç|rim|renal|digest|nervos|sistema|muscul|neurôn|glândula|insulina'),
        ('Zoologia', r'anima|inset|vertebrad|artrópod|mamífer|peixe|anfíbi|réptei|aves|molusco|anelíd'), ],
    'Inglês': [
        ('Ensino de língua inglesa', r'teach|learn|student|classroom|BNCC|lesson|skill|curricul|approach'),
        ('Gramática e vocabulário', r'verb|tense|word|phrase|synonym|pronoun|adjective|noun|replaced|meaning|connective|clause|prefix|suffix|preposition'),
        ('Compreensão de texto', r'.')],
    'Língua Portuguesa': [
        ('Tipologia e gêneros textuais', r'descritiv|narrativ|argumentativ|tipo textual|gênero|dissertativ'),
        ('Semântica e figuras de linguagem', r'figura|metáfora|ironia|sinônim|antônim|sentido|aumentativ|diminutiv|valor|ambigu|significad'),
        ('Conectivos e coesão', r'conectiv|conjunç|coes|conector'),
        ('Pontuação', r'vírgula|pontuaç|travess'),
        ('Classes de palavras e morfologia', r'adjetiv|substantiv|advérb|preposi|artigo|formação de palavra|locuç'),
        ('Reescrita e correção gramatical', r'reescr|substitu|modific|norma culta|correç')],
    'Raciocínio Lógico-Matemático': [
        ('Geometria', r'triângul|plano cartesiano'),
        ('Lógica proposicional', r'proposiç|negação|equivalente|Se .{3,60}, então|logicamente'),
        ('Probabilidade', r'probabil|dado comum'), ('Geometria', r'triângul|ângul|quadrad|retângul|área|plano cartesiano|perímetro|círcul|cub[oi]'),
        ('Porcentagem', r'%|por cento'), ('Análise combinatória', r'quantas (maneiras|formas)|anagram|de quantos modos'),
        ('Conjuntos', r'conjunto'), ('Sequências e padrões', r'sequência|termo')],
}


def assunto(q):
    """Enunciado primeiro (é onde está o tema); alternativas só se ele não decidir."""
    regras = REGRAS.get(q['materia'], [])
    alts = ' '.join(q['alternativas'])
    for txt in (q['enunciado'], q['enunciado'] + ' ' + alts):
        for nome, padrao in regras:
            if padrao == '.' and txt is q['enunciado']:
                continue
            if re.search(padrao, txt, re.I):
                return nome
    return GENERICO.get(q['materia'], q['materia'])
