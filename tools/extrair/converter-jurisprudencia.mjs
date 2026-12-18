// Converte o dataset de questões de jurisprudência (provas oficiais comentadas) para um lote
// no formato QuestionPayload, pronto para anexar ao seed-extra.
//
//   node tools/extrair/converter-jurisprudencia.mjs [entrada.json] [saida.json]
//   node tools/extrair/converter-jurisprudencia.mjs --autorais [entrada.json] [saida.json]
//   node tools/extrair/anexar-lote.mjs tools/extrair/lote-jurisprudencia.json
//   node tools/mapear-certames.mjs
//   node tools/relatorio-dificuldade.mjs tools/extrair/lote-jurisprudencia.json
//
// Entrada padrão: o dataset da meta "questões de jurisprudência" (fora do repositório);
// com --autorais, o dataset autoral da mesma meta. Saída padrão: lote-jurisprudencia.json
// (ou lote-jurisprudencia-autorais.json) ao lado deste script (regenerável; quem vale é o
// seed-extra). Reexecutar sobre um dataset ampliado é seguro: o anexar-lote deduplica por
// hash do enunciado contra seed-completo + seed-extra, então só o delta entra.
//
// Regras de conversão (18/12/2026):
// - EXCLUI anulada=sim e alerta_desatualizacao=sim (docs/criterios-juridicos.md: gabarito
//   obsoleto/súmula superada não entra). alerta=verificar entra: é pendência de conferência
//   da referência, não obsolescência confirmada.
// - materia = disciplina, com grafia unificada contra as matérias já existentes no
//   seed-extra (as 14 disciplinas do dataset já existiam com a mesma grafia; matéria fora
//   da lista conhecida é mantida como veio e avisada no relatório, sem inventar unificação).
// - assunto: classificação por palavra-chave na MESMA taxonomia de tools/extrair/assuntos.py
//   (tabela REGRAS_ASSUNTO abaixo, copiada de lá — manter em sincronia), tentando nesta
//   ordem: enunciado; referência+enunciado; enunciado+alternativas. Sem regra que case,
//   "Jurisprudência — <tribunal>". Assim o progresso slug(materia)/slug(assunto) cai nos
//   tópicos que o banco já usa, em vez de fragmentar em um assunto por questão.
// - origem PROVA; banca com grafia do banco (Cebraspe->CEBRASPE, Vunesp->VUNESP);
//   orgao/cargo/banca truncados nos limites de coluna (80/80/40) cortando primeiro o
//   sufixo após " – "/" — " (ex.: "– Conhecimentos Específicos") e só depois por palavra.
// - alternativas A–E não vazias, na ordem original (certo/errado fica ["Certo","Errado"],
//   como as 449 questões de 2 alternativas já no seed-extra); correta pelo gabarito.
// - explicacao = comentario_explicacao. fundamento = referencia_jurisprudencial (referência
//   objetiva). precedente = só quando a referência traz número certo (súmula, súmula
//   vinculante, tema, ADI/ADPF/ADC/ADO, RE/HC/SS, OJ, IRR), formatado com o tribunal
//   (ex.: "STF, Súmula Vinculante 24"); referência genérica sem número -> precedente vazio,
//   nunca número inventado. verificadoEm = data da conferência contra o dataset.
// - dificuldade: 1 = súmula (vinculante ou não) numerada citada direto na referência e
//   enunciado curto (<350 caracteres); 3 = cargo de carreira jurídica (juiz, promotor,
//   procurador, defensor, delegado federal, advogado da União) com enunciado longo
//   (>600) ou enunciado muito longo (>1.100) de qualquer cargo; 2 = resto.
// - concursos: matéria jurídica do edital recebe a etiqueta do certame cujo edital a inclui
//   (listas de tools/mapear-certames.mjs: PM-AM = Constitucional, Penal, Direitos Humanos,
//   Legislação Penal Especial, Penal/Processual Penal Militar; PC-AM = essas menos as
//   militares, mais Administrativo, Processual Penal, Medicina Legal, Criminologia).
//   Diferença para o mapear-certames: lá a etiqueta PM/PC só vem para questão FGV (banca
//   alvo); aqui a tese de tribunal superior é conteúdo nacional e o lote foi pedido para o
//   banco, então a etiqueta segue o edital, não a banca — o mapear-certames depois soma as
//   demais etiquetas (TJ-AM, PF, PRF, CREA-AM etc.) pelo critério dele. Matéria fora dos
//   dois editais (processo civil, tributário, trabalho, consumidor...) recebe JURIS-<ano>,
//   no padrão OAB-<ano>: um código único JURIS passaria de 800 questões quando o dataset
//   crescer e abriria um certame fantasma à venda (QuestaoService.MINIMO_SEM_MATERIAL);
//   fatiado por ano, fica abaixo do mínimo, fora do catálogo, mas presente no "Todos".
//   Nunca deixar concursos vazio: o QuestionPayload assumiria PM-AM+PC-AM para tudo.
// - enunciado: tira só o cabeçalho de caderno no padrão "BANCA – ÓRGÃO – Aplicação: AAAA ".
//   Enunciado só-comando genérico ("Assinale a alternativa CORRETA/INCORRETA:", MPMG 2022)
//   ganha prefixo de procedência "(órgão ano, questão N)": sem isso o hash do enunciado
//   colide entre questões distintas (e com questão genérica já no seed) e o anexar-lote
//   descartaria as demais como duplicadas. Duplicata real dentro do dataset (mesma banca,
//   ano, órgão, número e enunciado — FGV/OAB 2015 q76 veio 2x, a 2ª com comentário de
//   gabarito trocado) fica só a 1ª ocorrência, relatada; mesmo enunciado de provas
//   diferentes continua erro de validação.
// - valida o lote contra as regras do ImportService e os limites de coluna da entidade
//   Question; qualquer recusa provável aborta com código 1 antes de gravar.
//
// Modo --autorais (18/12/2026; autorização do Rafael para questões autorais fundamentadas
// nas súmulas/teses vigentes). Mesmo schema de entrada + origem=AUTORAL + ref_key; muda:
// - origem AUTORAL (procedência visível: a tela mostra "Autoral" pelo campo origem).
//   banca/orgao/cargo = null: no banco, autoral existente traz banca só quando é o estilo-
//   alvo (FGV, ACCESS...; orgao/cargo/ano nulos — docs/guia-lote-autoral.md); estas não têm
//   banca-alvo, e banca="AUTORAL" do dataset criaria uma banca fantasma no filtro de bancas
//   (QuestaoService.bancas lista toda banca não vazia). ano = 2026 (ano da produção).
// - fundamento obrigatório = referencia_jurisprudencial, sem fallback inventado; precedente
//   sempre numerado (toda referência autoral tem número; validação exige). 5 alternativas
//   obrigatórias. assunto/dificuldade/verificadoEm: mesmas regras das oficiais (sem cargo,
//   a dificuldade fica em 1–2: súmula direta + enunciado curto = 1, resto = 2).
// - concursos: PM-AM/PC-AM pela mesma lógica de edital. Fora dos editais, NÃO usa
//   JURIS-<ano>: são 2.665 autorais fora (de 3.390) e um JURIS-2026 único passaria longe dos
//   800 do MINIMO_SEM_MATERIAL, abrindo certame fantasma à venda; fatiar só por tribunal
//   também não basta (TST fora dos editais = 1.000; STJ = 713, colado no limite). Fatia por
//   tribunal + tipo de referência do ref_key: JURIS-<TRIBUNAL>-<TIPO> (TIPO = SUMULA, SV,
//   TEMA, OJ, IRR). Maior balde em 18/12/2026: JURIS-STJ-TEMA com 467 — todos < 800 e sem
//   material publicado, logo fora do catálogo/venda, presentes só no "Todos", como o
//   JURIS-<ano> das oficiais. Se um balde se aproximar de 800 num lote futuro, fatiar mais
//   (ex.: por matéria) antes de anexar.
import { readFileSync, writeFileSync } from 'node:fs'
import { homedir } from 'node:os'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { createHash } from 'node:crypto'

const aqui = dirname(fileURLToPath(import.meta.url))
const autorais = process.argv.includes('--autorais')
const posicionais = process.argv.slice(2).filter((a) => a !== '--autorais')
const entrada = posicionais[0] ?? join(homedir(),
  'workspace/goals/quest-es-de-jurisprud-ncia-de-provas-oficiais-para-o-qb-concurso/files/'
  + (autorais ? 'questoes-jurisprudencia-autorais.json' : 'questoes-jurisprudencia.json'))
const saida = posicionais[1] ?? join(aqui,
  autorais ? 'lote-jurisprudencia-autorais.json' : 'lote-jurisprudencia.json')
const VERIFICADO_EM = '2026-12-18'

const MATERIAS_CONHECIDAS = new Set([
  'Direito Constitucional', 'Direito Administrativo', 'Direito Penal', 'Direito Processual Penal',
  'Direito Civil', 'Direito Processual Civil', 'Direito Tributário', 'Direito do Trabalho',
  'Direito Processual do Trabalho', 'Direito do Consumidor', 'Direito Ambiental',
  'Direito Empresarial', 'Direitos Humanos', 'Direito Eleitoral', 'Direito Previdenciário',
  'Direito Financeiro', 'Direito Agrário', 'Direito da Criança e do Adolescente',
  'Legislação Penal Especial', 'Direito Penal Militar', 'Direito Processual Penal Militar',
  'Medicina Legal', 'Criminologia',
])
const MATERIA_UNIFICADA = {
  'Direito Processual Trabalhista': 'Direito Processual do Trabalho',
  'Direito Trabalhista': 'Direito do Trabalho',
  'Direito Tributario': 'Direito Tributário',
  'Direito Processual Penal ': 'Direito Processual Penal',
}
const BANCAS = {
  cebraspe: 'CEBRASPE', cespe: 'CEBRASPE', 'cespe/cebraspe': 'CEBRASPE', 'cespe-cebraspe': 'CEBRASPE',
  vunesp: 'VUNESP', fgv: 'FGV', ibade: 'IBADE', ibfc: 'IBFC', fcc: 'FCC', quadrix: 'Quadrix',
  aocp: 'AOCP', 'instituto aocp': 'AOCP', consulplan: 'Instituto Consulplan',
  'instituto consulplan': 'Instituto Consulplan', idecan: 'IDECAN', fundatec: 'FUNDATEC',
  // Sem o sufixo "(banca do MPMG)" do dataset: passava dos 40 da coluna e truncava feio.
  'fundep/gestão de concursos (banca do mpmg)': 'Fundep/Gestão de Concursos',
}
const EDITAL_PM = ['Direito Constitucional', 'Direito Penal', 'Direitos Humanos',
  'Legislação Penal Especial', 'Direito Penal Militar', 'Direito Processual Penal Militar']
const EDITAL_PC = ['Direito Constitucional', 'Direito Administrativo', 'Direito Penal',
  'Direito Processual Penal', 'Legislação Penal Especial', 'Direitos Humanos',
  'Medicina Legal', 'Criminologia']

// Tabela copiada de tools/extrair/assuntos.py (REGRAS), só as matérias jurídicas do dataset.
const REGRAS_ASSUNTO = {
  "Direito Constitucional": [
    ["Controle de constitucionalidade", "\\bADI\\b|\\bADC\\b|\\bADPF\\b|\\bADO\\b|inconstitucionalidade|controle (concentrado|difuso|de constitucionalidade|abstrato)|cláusula de reserva de plenário|súmula vinculante|reclamação"],
    ["Remédios constitucionais", "mandado de (segurança|injunção)|habeas|ação popular"],
    ["Processo legislativo", "projeto de lei|emenda (à|constitucional)|emendas|medida provisória|processo legislativo|sanç|veto|iniciativa|lei (complementar|delegada)|cláusula pétrea"],
    ["Poder Legislativo", "Comissão Parlamentar|\\bCPI\\b|deputad|senador|Câmara|Senado|Congresso|Assembleia Legislativa|parlamentar|Tribunal de Contas|vereador"],
    ["Organização do Estado", "intervenção|compet[êe]ncia (privativa|legislativa|concorrente|comum|material|para legislar)|Município|Estado-membro|Território|federativ|criação de|desmembra|região metropolitana"],
    ["Poder Executivo", "Presidente da República|crime de responsabilidade|impeachment|Ministro de Estado|Governador|Conselho da República"],
    ["Poder Judiciário e funções essenciais", "Supremo|Superior Tribunal|Conselho Nacional de Justiça|\\bCNJ\\b|magistra|\\bjuiz|Ministério Público|Defensoria|Advocacia|precatór"],
    ["Segurança pública", "polícia|segurança pública|estado de (defesa|sítio)|Forças Armadas"],
    ["Direitos políticos e nacionalidade", "nacionalidade|naturaliz|brasileiro nato|partidos? polític|elegib|eleiç|voto|plebiscit|referend"],
    ["Ordem social e econômica", "saúde|educação|cultur|indígen|índio|meio ambiente|ordem econômica|família|idoso|seguridade|comunicação social|assistência social|quilomb|desporto"],
    ["Direitos sociais", "direitos? socia|sindica|greve|trabalhador"],
    ["Teoria da Constituição", "poder constituinte|eficácia (plena|contida|limitada)|neoconstitucional|recepç|classific|interpretação|hermenêut|mutação|rígida|preâmbulo|Constituição de"],
    ["Administração pública na Constituição", "servidor|cargo público|concurso público|administração pública"],
  ],
  "Direito Processual Penal": [
    ["Recursos, revisão e habeas corpus", "recurso|apela|agravo|embargos|revisão criminal|habeas corpus|carta testemunhável|reformatio"],
    ["Tribunal do Júri", "júri|pronúncia|impronúncia|plenário|jurad"],
    ["Prisões e medidas cautelares", "prisão (em flagrante|preventiva|temporária|domiciliar)|flagrante|cautelar|fiança|liberdade provisória|relaxament"],
    ["Competência", "competên|foro|conexão|continência|Justiça Federal|local do crime"],
    ["Provas", "prova|perícia|testemunh|interrogat|reconhecimento|busca e apreensão|interceptaç|exame de corpo|confissão|acareaç|ilícit"],
    ["Inquérito policial", "inquérito|indici|investiga|autoridade policial|delegad"],
    ["Ação penal", "ação penal|queixa|denúncia|representação|ofendid|renúncia|perempção|ação privada|assistente"],
    ["Competência, procedimentos e recursos", "cita(ção|d)|procedimento|resposta à acusação|audiência|sentença|absolv|nulidade|Juizado|emendatio|mutatio|questão prejudicial|sequestro|restituição"],
  ],
  "Direito Penal": [
    ["Crimes contra a dignidade sexual", "estupr|libidinos|assédio sexual|importunação|violação sexual|prostitui"],
    ["Crimes contra a Administração Pública", "peculat|concussão|corrup|prevaric|desacat|resistência|desobed|contraband|descaminho|funcionário público|denunciação caluniosa|falso testemunho|favorecimento|advocacia administrativa|fraude processual|exercício arbitrário|comunicação falsa"],
    ["Penas e extinção da punibilidade", "prescri|dosimetria|pena-base|reincid|agravante|atenuante|regime|substituição|restritiv|perdão|decadência|extinção da punib|multa|indulto|medida de segurança|aplicação da pena|sursis|suspensão condicional|maus antecedentes|confissão"],
    ["Crimes contra a fé pública", "falsific|falsidade|documento falso|moeda|falsa identidade"],
    ["Aplicação da lei penal", "abolitio|lei penal|retroat|extraterritor|territorialid|lugar do crime|tempo do crime|lei nova|lei posterior|continuidade típico|especialidade|consunção|insignificância|lei (excepcional|temporária)"],
    ["Excludentes e culpabilidade", "legítima defesa|estado de necessidade|estrito|exercício regular|coação|obediência|inimput|imputab|embriag|excludente|erro de proibição|culpabilidade|semi-imput|doença mental"],
    ["Concurso de pessoas e de crimes", "concurso (de|formal|material)|crime continuado|continuidade delitiva|partícip|participa|coautor|autoria|concurso"],
    ["Teoria do crime", "tentativa|tentad|desistência|arrependimento|crime impossível|erro|nexo|causa(lidade)?\\b|dolo eventual|culpa consciente|omiss|garantidor|preterdol|consuma(ção|do)"],
    ["Crimes contra o patrimônio", "furt|roub|estelionat|extors|apropriação indébita|recepta|subtra|patrimôn|dano"],
    ["Crimes contra a pessoa", "homicíd|lesão|lesões|aborto|calúnia|difama|injúria|honra|ameaça|sequestr|cárcere|constrangimento|abandono|infanticíd|matar|morte|perigo"],
  ],
  "Direito Processual Civil": [
    ["Tutela provisória", "tutela (provisória|antecipada|de urgência|da evidência|de evidência|cautelar)|liminar"],
    ["Recursos e precedentes", "recurso|apela|agravo|embargos de declaração|embargos de divergência|precedente|repetitiv|reclamação|IRDR|assunção de competência|acórdão|rescisória"],
    ["Execução e cumprimento de sentença", "execu|cumprimento de sentença|penhora|impugnação ao cumprimento|embargos à|título (executivo|extrajudicial|judicial)|arremat"],
    ["Procedimentos especiais", "ação monitória|inventário|possessóri|reintegração|consignação|ação civil pública|mandado de segurança|ação popular|Juizado|embargos de terceiro|usucapião|alimentos|divórcio|interdição|arbitra|família|coletiv|demarcaç|dissolução"],
    ["Competência", "competên|foro|conexão|prevenção|Justiça Federal|incompet"],
    ["Partes, litisconsórcio e intervenção de terceiros", "litiscons|denunciação|chamamento|assist[êe]n|intervenção|amicus|desconsideração|gratuidade|advogad|honorári|substituição processual|legitimi|curador"],
    ["Provas e sentença", "prova|perícia|perito|testemunh|depoimento|sentença|coisa julgada|julgamento antecipado|documento|confiss|audiência de instrução"],
    ["Petição inicial, citação e resposta", "petição inicial|contesta|reconven|citaç|cita(d|r)|revel|conciliaç|mediação|emenda|desist|indefer|pedido"],
    ["Atos e prazos processuais", "prazo|intima|negócio jurídico processual|ato processual|nulidade|suspens|suspei|impediment"],
  ],
  "Direito Administrativo": [
    ["Improbidade administrativa", "improbidade"],
    ["Responsabilidade civil do Estado", "indeniza|responsabilidade (civil|objetiva|subjetiva|do Estado)|regresso|\\bdanos?\\b"],
    ["Bens públicos e intervenção na propriedade", "desapropri|tombament|servidão|requisição|limitaç(ão|ões) administrativa|bem público|bens públicos|ocupação temporária|expropria|uso de bem|imóvel"],
    ["Licitações e contratos", "licita|contrato administrativo|pregão|inexigib|concorrência|contratad"],
    ["Serviços públicos", "concess|permiss|parceria público|serviço público|serviços públicos|\\bPPP\\b|usuári|consórcio"],
    ["Agentes públicos", "servidor|cargo|concurso|aposentad|remunera|estabilidade|empregado público|demiss|nomea|agente público"],
    ["Processo administrativo", "processo administrativo|recurso administrativo|9\\.784|contraditório"],
    ["Poderes administrativos", "poder de polícia|poder (disciplinar|hierárquico|regulamentar|normativo)|delega|avoca|multa|interdi"],
    ["Atos administrativos", "ato administrativo|atos administrativos|revoga|anula|convalid|discricion|motiv|autotutela|licença|alvará"],
    ["Organização administrativa", "autarquia|fundação|empresa pública|sociedade de economia|agência|organizaç(ão|ões) social|OSCIP|terceiro setor|entidade"],
    ["Controle da administração", "controle|Tribunal de Contas|acesso à informação|transparência"],
  ],
  "Direito Tributário": [
    ["Imunidades e isenções", "imun|isenç|isent"],
    ["Limitações ao poder de tributar", "anterioridade|princípio|legalidade|irretroat|confisco|noventa|exercício financeiro|majora|aument"],
    ["Execução fiscal e processo tributário", "execução fiscal|certidão|embargos|ação (anulatória|declaratória|de repetição|de consignação|cautelar)|mandado de segurança|processo administrativo fiscal|repetição|restitui|exceção de pré"],
    ["Responsabilidade tributária", "responsab|sucess|solid[áa]ri|sócio|administrador|substitui"],
    ["Crédito tributário", "lançamento|decad|prescri|parcelament|moratória|suspens|extinç|crédito tributário|compensaç|remissão|anistia|denúncia espontânea|homologa"],
    ["Impostos em espécie", "\\bIPTU\\b|\\bICMS\\b|\\bISS\\b|\\bIPVA\\b|\\bITR\\b|\\bITBI\\b|\\bITCMD\\b|\\bIPI\\b|\\bIOF\\b|Imposto|\\bIR(PF|PJ)?\\b"],
    ["Espécies tributárias", "taxa|contribuiç|empréstimo compulsório|tributo"],
  ],
  "Direito Civil": [
    ["Sucessões", "testament|herdeir|herança|falec|inventár|sucess|legat|legítima|meeir|morreu|morte de"],
    ["Família", "casament|casad[oa]s?\\b|regime de bens|comunhão|separação|divórci|união estável|alimentos|paternidade|filiação|guarda|curatela|tutela\\b|bem de família|parentesco|noiv"],
    ["Direitos reais", "usucapi|posse|possuidor|propriedade|servidão|usufrut|hipoteca|penhor|superfície|condomín|condômin|vizinh|prédio|esbulh|anticrese|laje|benfeitoria|tesouro|muro"],
    ["Contratos", "contrat|compra e venda|doaç|doou|locaç|locador|aluguel|alug|mútuo|comodato|empreita|fiança|fiador|mandato|mandatári|depósito|transporte|segur|evicç|vício redibit|empresta|vendeu|venda|preliminar"],
    ["Responsabilidade civil", "indeniza|dano|responsab|ilícito|acidente|culpa|reparaç|ofens"],
    ["Obrigações", "obrigaç|devedor|credor|dívida|pagament|novação|mora\\b|cláusula penal|solidár|cessão|assunção|compensaç|quitaç|arras"],
    ["Negócio jurídico e prescrição", "negócio jurídico|coação|dolo|erro|lesão|estado de perigo|simulaç|fraude contra|prescri|decad|condição|encargo|termo"],
    ["Pessoas e direitos da personalidade", "capaz|capacidade|personalidade|ausen|domicílio|pessoa jurídica|fundação|associaç|imagem|nome|nascituro|emancip|corpo|comoriência"],
  ],
  "Direito Processual do Trabalho": [
    ["Recursos trabalhistas", "recurso|agravo|embargos de declaração|depósito recursal|acórdão"],
    ["Execução trabalhista", "execu|penhora|embargos|liquidaç|bens|leilão|arremat"],
    ["Audiência e provas", "audiência|testemunh|prova|perícia|perito|preposto|depoimento|revel|confiss|arquiv"],
    ["Competência e dissídios", "competên|dissídio|mandado de segurança|ação (rescisória|de cumprimento|civil pública)|rescisória|homologação"],
    ["Partes, petição e atos processuais", "petição|reclamação|custas|honorári|advogad|notifica|prazo|jus postulandi|procurador|sumaríssimo|contest|reconven|exceção|acordo"],
  ],
  "Direito do Consumidor": [
    ["CDC — vício do produto e do serviço", "vício|defeituos|garantia|conserto|assistência técnica|prazo decadencial|decad"],
    ["CDC — responsabilidade pelo fato do produto", "acidente|fato do (produto|serviço)|lesões|risco|segurança|prescri|danos (físicos|à saúde)|ferid|explo"],
    ["CDC — práticas comerciais e publicidade", "publicidade|propagand|oferta|abusiv|anúnci|cobrança|cadastro|venda casada|orçamento|amostra|banco de dados|negativa"],
    ["CDC — proteção contratual", "contrat|cláusula|arrepend|adesão|plano de saúde|consórcio|financiament"],
    ["CDC — relação de consumo e defesa em juízo", "relação de consumo|consumidor(a)? (por equiparação|final)|destinatári|ação (coletiva|civil)|inversão do ônus|desconsidera|foro|Ministério Público|associaç"],
  ],
  "Direito Ambiental": [
    ["Licenciamento e política ambiental", "licenci|impacto ambiental|\\bEIA\\b|\\bCONAMA\\b|\\bSISNAMA\\b|audiência pública"],
    ["Unidades de conservação", "unidades? de conservação|parque|reserva (biológica|extrativista|particular)|estação ecológica|\\bAPA\\b|\\bSNUC\\b"],
    ["Código Florestal", "florest|preservação permanente|\\bAPP\\b|reserva legal|vegetação|Mata Atlântica|Amazônia"],
    ["Responsabilidade ambiental", "responsab|dano|infração|crime|multa|repara|poluid|sanç"],
    ["Recursos hídricos e saneamento", "hídric|outorga|\\bágua|saneamento|resíduos|esgot"],
    ["Competências ambientais", "competência|legislar|Município"],
  ],
  "Direito Empresarial": [
    ["Títulos de crédito", "cheque|nota promiss|duplicata|letra de câmbio|endoss|aval|títulos? de crédito|cédula|protesto|warrant"],
    ["Falência e recuperação", "falência|falid|recuperaç|massa"],
    ["Sociedades", "sociedade|sóci[oa]|acionist|companhia|ações|quota|cota|assembleia|administrador|S\\.A|S/A"],
    ["Propriedade industrial", "marca|patente|invenç|desenho industrial|\\bINPI\\b|modelo de utilidade"],
    ["Contratos empresariais", "contrato|franquia|representação comercial|comissão|arrendamento|fomento|factoring|fiduciári|agência|locaç"],
    ["Empresário e estabelecimento", "empresári|estabelecimento|trespasse|registro|Junta|nome empresarial|microempre|escritura"],
  ],
  "Direitos Humanos": [
    ["Sistema interamericano", "Interamerican|São José|Pacto de San|\\bOEA\\b|Americana"],
    ["Sistema global", "Nações Unidas|\\bONU\\b|Declaração Universal|Pacto Internacional|Conselho de Direitos Humanos|Tribunal Penal Internacional|Convenção"],
    ["Grupos vulneráveis", "deficiência|indígena|quilombola|idos[oa]|mulher|refugiad|migra|racial|raça|negr|LGBT|gênero|criança|tortura|trabalho escravo|crença|relig"],
  ],
  "Direito do Trabalho": [
    ["Direito coletivo do trabalho", "sindica|greve|norma coletiva|convenção coletiva|acordo coletivo|dissídio|\\bCIPA\\b|\\bCCT\\b|\\bACT\\b"],
    ["Extinção do contrato e estabilidade", "justa causa|dispensa|aviso prévio|verbas rescis|rescis|estabilidade|garantia (de|no) emprego|pedido de demissão|gestante|despedid|demiti|\\bFGTS\\b|extinção"],
    ["Jornada, intervalos e férias", "jornada|hora(s)? extra|intervalo|férias|noturn|banco de horas|sobreaviso|compensação|repouso|feriado|turno|horário"],
    ["Remuneração e salário", "salári|remunera|gratifica|comiss|equipara|gorjet|prêmio|insalubr|periculos|adicional|ajuda de custo|diárias|desconto|vale"],
    ["Relação e contrato de trabalho", "vínculo|contrato|terceiriza|doméstic|aprendiz|estagi|autônom|grupo econômico|sucess|transfer|intermitente|teletrabalho|empregador|suspens|interrup"],
  ],
  "Direito Eleitoral": [
    ["Inelegibilidade e registro de candidatura", "inelegib|elegib|registro (de|da) candidat|desincompatib|convenç"],
    ["Propaganda eleitoral", "propaganda|impulsion|rede social|comício|outdoor"],
    ["Partidos políticos", "partid|federaç|fidelidade|coligaç"],
    ["Ações e crimes eleitorais", "\\bAIJE\\b|\\bAIME\\b|ação|crime|captação|abuso|recurso"],
  ],
}

const hashDe = (t) => createHash('sha256').update(t.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase()
  .replace(/[^a-z0-9 ]/g, ' ').replace(/\s+/g, ' ').trim(), 'utf8').digest().subarray(0, 16).toString('hex')

const truncamentos = []
function truncar(valor, limite, campo, id) {
  let v = (valor ?? '').trim().replace(/\s+/g, ' ')
  if (v.length <= limite) return v
  const original = v
  while (v.length > limite) {
    const corte = Math.max(v.lastIndexOf(' – '), v.lastIndexOf(' — '), v.lastIndexOf(' - '))
    if (corte < 20) break
    v = v.slice(0, corte).trim()
  }
  if (v.length > limite) v = v.slice(0, limite).replace(/\s+\S*$/, '').trim()
  truncamentos.push(`${id} ${campo}: "${original}" -> "${v}"`)
  return v
}

function assuntoDe(r, materia, alternativas) {
  const regras = (REGRAS_ASSUNTO[materia] ?? []).map(([nome, padrao]) => [nome, new RegExp(padrao, 'i')])
  const textos = [r.enunciado, `${r.referencia_jurisprudencial} ${r.enunciado}`,
    `${r.enunciado} ${alternativas.join(' ')}`]
  for (const texto of textos) {
    for (const [nome, re] of regras) if (re.test(texto)) return { assunto: nome, fallback: false }
  }
  return { assunto: `Jurisprudência — ${r.tribunal}`, fallback: true }
}

// Precedente só com número certo na referência; devolve "" para referência genérica.
function precedenteDe(r) {
  const ref = r.referencia_jurisprudencial ?? ''
  const achados = [] // [posição, texto]
  const lista = (s) => s.split(/\s*(?:,|e)\s*/).filter(Boolean)
  const varrer = (re, montar) => {
    for (const m of ref.matchAll(re)) montar(m)
  }
  varrer(/Súmulas?\s+Vinculantes?\s*(?:n[ºo.]?\s*)?(\d+(?:\s*(?:,|e)\s*\d+)*)/gi, (m) => {
    for (const n of lista(m[1])) achados.push([m.index, `STF, Súmula Vinculante ${n}`])
  })
  varrer(/Súmulas?\s+(?:n[ºo.]?\s*)?(\d+(?:\s*(?:,|e)\s*\d+)*)(?:\s+(?:do|da)\s+(STF|STJ|TST|TSE)|\s+(STF|STJ|TST|TSE)\b)?/gi, (m) => {
    const tribunal = m[2] ?? m[3] ?? r.tribunal
    for (const n of lista(m[1])) achados.push([m.index, `${tribunal}, Súmula ${n}`])
  })
  varrer(/Temas?\s+(?:n[ºo.]?\s*)?([\d.]+(?:\s*(?:,|e)\s*[\d.]+)*)/gi, (m) => {
    const contexto = ref.slice(m.index, m.index + 70)
    const tribunal = contexto.match(/\b(STF|STJ|TST|TSE)\b/)?.[1] ?? r.tribunal
    const sufixo = /repercussão geral/i.test(contexto) ? ' (repercussão geral)'
      : /repetitivo/i.test(contexto) ? ' (recurso repetitivo)'
      : /\bIRR\b/.test(contexto) ? ' (IRR)' : ''
    for (const n of lista(m[1])) achados.push([m.index, `${tribunal}, Tema ${n}${sufixo}`])
  })
  varrer(/\b(ADI|ADPF|ADC|ADO)s?\s+([\d.]+(?:\s*(?:,|e)\s*[\d.]+)*)/g, (m) => {
    for (const n of lista(m[2])) achados.push([m.index, `${r.tribunal}, ${m[1]} ${n}`])
  })
  varrer(/\b(RE|HC|SS|MS|Rcl|ARE|REsp)\s+([\d.]+(?:\/[A-Z]{2})?)/g, (m) => {
    achados.push([m.index, `${r.tribunal}, ${m[1]} ${m[2]}`])
  })
  varrer(/Orientação Jurisprudencial\s*(?:n[ºo.]?\s*)?(\d+)(?:\s+da\s+(SDI-I|SDI-II|SDC))?/gi, (m) => {
    achados.push([m.index, `${r.tribunal}, Orientação Jurisprudencial ${m[1]}${m[2] ? ` da ${m[2]}` : ''}`])
  })
  // Formato do dataset autoral: "Orientação Jurisprudencial SDI-1-T-2 — TST" (o órgão
  // fracionário faz parte da numeração oficial da OJ; mantém-se como veio).
  varrer(/Orientação Jurisprudencial\s+((?:SDI-\d(?:-T)?|SDC|PLENO)-\d+)/gi, (m) => {
    achados.push([m.index, `${r.tribunal}, Orientação Jurisprudencial ${m[1]}`])
  })
  varrer(/\bIRR\s*(?:n[ºo.]?\s*)?(\d+)/g, (m) => {
    achados.push([m.index, `${r.tribunal}, IRR ${m[1]}`])
  })
  const vistos = new Set()
  return achados.sort((a, b) => a[0] - b[0]).map(([, texto]) => texto)
    .filter((texto) => !vistos.has(texto) && vistos.add(texto)).join('; ')
}

function dificuldadeDe(r) {
  const sumulaDireta = /^Súmulas?\s+(Vinculantes?\s+)?(n[ºo.]?\s*)?\d+/.test(r.referencia_jurisprudencial ?? '')
  if (sumulaDireta && r.enunciado.length < 350) return 1
  const carreiraJuridica = /juiz|promotor|procurador|defensor|delegado de polícia federal|advogado da união/i
    .test(r.cargo ?? '')
  if ((carreiraJuridica && r.enunciado.length > 600) || r.enunciado.length > 1100) return 3
  return 2
}

function concursosDe(materia, ano) {
  const marcados = []
  if (EDITAL_PM.includes(materia)) marcados.push('PM-AM')
  if (EDITAL_PC.includes(materia)) marcados.push('PC-AM')
  if (marcados.length) return marcados
  return [`JURIS-${ano ?? 'SEM-ANO'}`]
}

// Autoral fora dos editais: JURIS-<TRIBUNAL>-<TIPO> (ver cabeçalho — JURIS-<ano> ou
// JURIS-<tribunal> passaria dos 800 do MINIMO_SEM_MATERIAL e abriria certame à venda).
const TIPO_JURIS = {
  sumula: 'SUMULA', sumula_vinculante: 'SV', tese_repercussao_geral: 'TEMA',
  tese_repetitivo: 'TEMA', tese_irr: 'IRR', orientacao_jurisprudencial: 'OJ',
}
function concursosAutoralDe(r, materia) {
  const marcados = []
  if (EDITAL_PM.includes(materia)) marcados.push('PM-AM')
  if (EDITAL_PC.includes(materia)) marcados.push('PC-AM')
  if (marcados.length) return marcados
  const tipoRef = (r.ref_key ?? '').split('|')[1]
  let tipo = TIPO_JURIS[tipoRef]
  if (!tipo) { // sem ref_key utilizável, deriva da referência formatada
    const ref = r.referencia_jurisprudencial ?? ''
    tipo = /Súmula Vinculante/i.test(ref) ? 'SV'
      : /Orientação Jurisprudencial/i.test(ref) ? 'OJ'
      : /\bIRR\b/.test(ref) ? 'IRR'
      : /Tema/i.test(ref) ? 'TEMA' : 'SUMULA'
  }
  return [`JURIS-${r.tribunal}-${tipo}`]
}

const registros = JSON.parse(readFileSync(entrada, 'utf8'))
if (autorais && registros.some((r) => r.origem !== 'AUTORAL')) {
  console.error('--autorais exige origem=AUTORAL em todos os registros da entrada — abortando.')
  process.exit(1)
}
if (!autorais && registros.some((r) => r.origem === 'AUTORAL')) {
  console.error('entrada tem registros AUTORAL; rode com --autorais — abortando.')
  process.exit(1)
}
const excluidas = []
const lote = []
const tribunais = [] // paralelo ao lote, só para o relatório (não vai para o seed)
const avisos = new Map() // mensagem -> ocorrências (agrupa matéria fora da lista)
let assuntoFallback = 0
let cabecalhoRemovido = 0
let enunciadoGenerico = 0
const duplicadasInternas = []
const provasVistas = new Map() // banca|ano|órgão|número|hash(enunciado) -> id da 1ª ocorrência

for (const r of registros) {
  const id = autorais
    ? `${r.tribunal} ${r.referencia_jurisprudencial} q${r.numero_questao}`
    : `${r.banca} ${r.ano} ${r.orgao_concurso} q${r.numero_questao}`
  if (r.anulada === 'sim' || r.alerta_desatualizacao === 'sim') {
    excluidas.push(`${id} [${r.disciplina}] ${r.anulada === 'sim' ? 'anulada' : 'alerta_desatualizacao=sim'} — ${r.referencia_jurisprudencial}`)
    continue
  }
  const materiaBruta = (r.disciplina ?? '').trim().replace(/\s+/g, ' ')
  const materia = MATERIA_UNIFICADA[materiaBruta] ?? materiaBruta
  if (!MATERIAS_CONHECIDAS.has(materia)) {
    const aviso = `matéria fora da lista conhecida: "${materia}" (mantida como veio)`
    avisos.set(aviso, (avisos.get(aviso) ?? 0) + 1)
  }

  const alternativas = ['a', 'b', 'c', 'd', 'e']
    .map((letra) => (r[`alternativa_${letra}`] ?? '').trim()).filter(Boolean)
  let correta
  if (/^[A-E]$/.test(r.gabarito ?? '')) correta = 'ABCDE'.indexOf(r.gabarito)
  else correta = alternativas.findIndex((a) => a.toLowerCase() === (r.gabarito ?? '').trim().toLowerCase())

  let enunciado = (r.enunciado ?? '').trim()
  const semCabecalho = enunciado.replace(/^\S+\s+–\s+.+?\s+–\s+Aplicação:\s*\d{4}\s+/, '')
  if (semCabecalho !== enunciado) { cabecalhoRemovido++; enunciado = semCabecalho }
  if (!autorais) {
    // Duplicata real do dataset: mesma prova e mesmo enunciado — fica a 1ª ocorrência.
    const chaveProva = [r.banca, r.ano, r.orgao_concurso, r.numero_questao, hashDe(enunciado)].join('|')
    if (provasVistas.has(chaveProva)) {
      duplicadasInternas.push(`${id} [${r.disciplina}] duplicata interna de ${provasVistas.get(chaveProva)} — ${r.referencia_jurisprudencial}`)
      continue
    }
    provasVistas.set(chaveProva, id)
    // Só-comando genérico: prefixo de procedência para o hash não colidir (ver cabeçalho).
    if (/^Assinale a alternativa (correta|incorreta):?$/i.test(enunciado)) {
      enunciado = `(${r.orgao_concurso} ${r.ano}, questão ${r.numero_questao}) ${enunciado}`
      enunciadoGenerico++
    }
  }

  const { assunto, fallback } = assuntoDe(r, materia, alternativas)
  if (fallback) assuntoFallback++
  const ano = Number.parseInt(r.ano, 10)
  // Autoral: fundamento é a referência, sem fallback — vazio reprova na validação abaixo.
  const fundamento = (r.referencia_jurisprudencial ?? '').trim()
    || (autorais ? '' : `Jurisprudência do ${r.tribunal} — ${materia}`)

  tribunais.push(r.tribunal)
  lote.push({
    materia,
    assunto,
    origem: autorais ? 'AUTORAL' : 'PROVA',
    // Autoral sem banca-alvo: banca/orgao/cargo null (ver cabeçalho).
    banca: autorais ? null
      : truncar(BANCAS[(r.banca ?? '').trim().toLowerCase()] ?? r.banca, 40, 'banca', id),
    ano: Number.isNaN(ano) ? null : ano,
    orgao: autorais ? null : truncar(r.orgao_concurso, 80, 'orgao', id),
    cargo: autorais ? null : truncar(r.cargo, 80, 'cargo', id),
    fundamento,
    dificuldade: dificuldadeDe(r),
    enunciado,
    alternativas,
    correta,
    explicacao: (r.comentario_explicacao ?? '').trim(),
    concursos: autorais ? concursosAutoralDe(r, materia)
      : concursosDe(materia, Number.isNaN(ano) ? null : ano),
    precedente: precedenteDe(r),
    verificadoEm: VERIFICADO_EM,
  })
}

// Validação: ImportService.validar + limites de coluna de Question + explicacao/fundamento
// obrigatórios neste lote (comentário é o ponto da extração).
const erros = []
const hashes = new Map()
lote.forEach((q, i) => {
  const linha = autorais
    ? `linha ${i + 1} (${tribunais[i]} ${q.fundamento})`
    : `linha ${i + 1} (${q.banca} ${q.ano} ${q.orgao})`
  if (!q.materia) erros.push(`${linha}: materia obrigatória`)
  if (q.materia.length > 60) erros.push(`${linha}: materia > 60 (${q.materia.length})`)
  if (!q.assunto?.trim()) erros.push(`${linha}: assunto obrigatório`)
  if (q.assunto.length > 120) erros.push(`${linha}: assunto > 120 (${q.assunto.length})`)
  if (q.enunciado.trim().length < 15) erros.push(`${linha}: enunciado curto demais`)
  if (q.alternativas.length < 2 || q.alternativas.length > 5) {
    erros.push(`${linha}: ${q.alternativas.length} alternativas (esperado 2–5)`)
  }
  if (q.alternativas.some((a) => !a.trim())) erros.push(`${linha}: alternativa vazia`)
  if (q.alternativas.some((a) => a.length > 1000)) erros.push(`${linha}: alternativa > 1000`)
  if (q.correta < 0 || q.correta >= q.alternativas.length) erros.push(`${linha}: correta fora do intervalo`)
  if (![1, 2, 3].includes(q.dificuldade)) erros.push(`${linha}: dificuldade fora de 1–3`)
  if (!q.explicacao) erros.push(`${linha}: explicacao vazia`)
  if (!q.fundamento) erros.push(`${linha}: fundamento vazio`)
  if (autorais) {
    // Regras do lote autoral (AGENTS.md): 5 alternativas, fundamento e precedente numerado.
    if (q.origem !== 'AUTORAL') erros.push(`${linha}: origem deveria ser AUTORAL`)
    if (q.alternativas.length !== 5) erros.push(`${linha}: autoral com ${q.alternativas.length} alternativas (esperado 5)`)
    if (!q.precedente) erros.push(`${linha}: precedente vazio (referência sem número?)`)
  }
  if ((q.banca ?? '').length > 40) erros.push(`${linha}: banca > 40`)
  if ((q.orgao ?? '').length > 80) erros.push(`${linha}: orgao > 80`)
  if ((q.cargo ?? '').length > 80) erros.push(`${linha}: cargo > 80`)
  if (!/^\d{4}-\d{2}-\d{2}$/.test(q.verificadoEm)) erros.push(`${linha}: verificadoEm inválido`)
  for (const c of q.concursos) {
    if (c.length > 20 || !/^[A-Z0-9]{2,10}(-[A-Z0-9]{2,10})*$/.test(c)) {
      erros.push(`${linha}: concurso inválido '${c}'`)
    }
  }
  const h = hashDe(q.enunciado)
  if (hashes.has(h)) erros.push(`${linha}: enunciado duplicado dentro do lote (linha ${hashes.get(h) + 1})`)
  hashes.set(h, i)
})

const contar = (f) => {
  const m = {}
  for (const q of lote) { const k = f(q); m[k] = (m[k] ?? 0) + 1 }
  return Object.fromEntries(Object.entries(m).sort((a, b) => b[1] - a[1]))
}
console.log(`entrada: ${entrada}`)
console.log(`registros lidos: ${registros.length}`)
console.log(`excluídas: ${excluidas.length}`)
for (const e of excluidas) console.log(`  - ${e}`)
console.log(`convertidas: ${lote.length}${autorais ? ' (autorais)' : ''}`)
console.log('por tribunal:', JSON.stringify(Object.fromEntries(
  Object.entries(tribunais.reduce((m, t) => ((m[t] = (m[t] ?? 0) + 1), m), {}))
    .sort((a, b) => b[1] - a[1]))))
console.log('por matéria:', JSON.stringify(contar((q) => q.materia)))
console.log('por concursos:', JSON.stringify(contar((q) => q.concursos.join('+'))))
console.log('por dificuldade:', JSON.stringify(contar((q) => q.dificuldade)))
console.log('por nº de alternativas:', JSON.stringify(contar((q) => q.alternativas.length)))
console.log('por banca:', JSON.stringify(contar((q) => q.banca)))
console.log(`assuntos distintos: ${new Set(lote.map((q) => `${q.materia}/${q.assunto}`)).size} (fallback "Jurisprudência — tribunal": ${assuntoFallback})`)
console.log('assuntos:', JSON.stringify(contar((q) => `${q.materia} / ${q.assunto}`), null, 0))
console.log(`com precedente numerado: ${lote.filter((q) => q.precedente).length}; sem (referência genérica): ${lote.filter((q) => !q.precedente).length}`)
console.log(`cabeçalhos de caderno removidos do enunciado: ${cabecalhoRemovido}`)
console.log(`enunciados genéricos desambiguados com procedência: ${enunciadoGenerico}`)
console.log(`duplicatas internas descartadas: ${duplicadasInternas.length}`)
for (const d of duplicadasInternas) console.log(`  - ${d}`)
console.log(`truncamentos de coluna: ${truncamentos.length}`)
for (const t of [...new Set(truncamentos)]) console.log(`  - ${t}`)
for (const [a, n] of avisos) console.log(`AVISO: ${a} (${n}x)`)
if (erros.length) {
  console.error(`\n${erros.length} erro(s) de validação — lote NÃO gravado:`)
  for (const e of erros) console.error(`  - ${e}`)
  process.exit(1)
}
writeFileSync(saida, JSON.stringify(lote, null, 2) + '\n')
console.log(`gravado: ${saida} (${lote.length} questões)`)
