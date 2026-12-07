// Classifica as questões de PROVA oficial do seed-extra que chegaram sem assunto.
//
//   node tools/classificar-provas.mjs relatorio   mostra a cobertura sem gravar
//   node tools/classificar-provas.mjs gravar      grava materia/assunto/orgao/cargo/ano no seed-extra
//
// Sem assunto o ImportService recusa a questão ("assunto obrigatorio"): as provas importadas
// pelo pipeline tools/extrair nunca chegavam ao banco. Este script:
//   1. normaliza a matéria (ex.: "Noções de Direito Constitucional" -> "Direito Constitucional");
//      matérias compostas ("Direito e Legislação Específica", "Conhecimentos Gerais"...) são
//      resolvidas questão a questão pelas regras de assunto;
//   2. atribui o assunto por palavras-chave (primeira regra que casa, dentro da matéria);
//      sem regra, o assunto vira "Diversos" — honesto e filtrável, para revisão posterior;
//   3. extrai orgao/cargo/ano do campo fundamento ("Prova oficial PC-AM 2022 (FGV) — Investigador").
// Só mexe em questões PROVA com assunto vazio; é idempotente.
import { readFileSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const raiz = join(dirname(fileURLToPath(import.meta.url)), '..')
const arq = join(raiz, 'backend/src/main/resources/seed-extra.json')

/** Matéria do caderno -> matéria canônica. null = composta, decide pela regra de assunto. */
const MATERIA = {
  'Língua Portuguesa': 'Língua Portuguesa',
  'Raciocínio Lógico-Matemático': 'Raciocínio Lógico-Matemático',
  'Matemática': 'Raciocínio Lógico-Matemático',
  'Matemática Financeira e Estatística': 'Matemática Financeira e Estatística',
  'Direito Constitucional': 'Direito Constitucional',
  'Noções de Direito Constitucional': 'Direito Constitucional',
  'Direito Administrativo': 'Direito Administrativo',
  'Noções de Direito Administrativo': 'Direito Administrativo',
  'Direito Penal': 'Direito Penal',
  'Direito Processual Penal': 'Direito Processual Penal',
  'Noções de Direito Penal e Processual Penal': null,
  'Direito Penal e Processual Penal': null,
  'Legislação Penal Especial': 'Legislação Penal Especial',
  'Legislação Especial Penal': 'Legislação Penal Especial',
  'Noções de Informática': 'Noções de Informática',
  'Noções de Medicina Legal': 'Medicina Legal',
  'Medicina Legal': 'Medicina Legal',
  'Criminologia': 'Criminologia',
  'Legislação Institucional': 'Legislação Institucional',
  'Legislação do Estado do Amazonas': 'Legislação do Estado do Amazonas',
  'Geografia do Amazonas': 'Geografia do Amazonas',
  'História do Amazonas': 'História do Amazonas',
  'Geografia e História do Amazonas': null,
  'Direito Civil': 'Direito Civil',
  'Direito Processual Civil': 'Direito Processual Civil',
  'Direito Civil e Processual Civil': null,
  'Direito Civil e Empresarial': null,
  'Direito Empresarial': 'Direito Empresarial',
  'Direito Tributário': 'Direito Tributário',
  'Noções de Direito Tributário': 'Direito Tributário',
  'Direito Tributário e Financeiro': null,
  'Direito Financeiro e Tributário': null,
  'Direito Tributário e Processo Tributário': 'Direito Tributário',
  'Direito Financeiro': 'Direito Financeiro',
  'Legislação Tributária Estadual': 'Legislação Tributária Estadual',
  'Direito Ambiental': 'Direito Ambiental',
  'Direito Eleitoral': 'Direito Eleitoral',
  'Direitos Humanos': 'Direitos Humanos',
  'Direito da Criança e do Adolescente': 'Direito da Criança e do Adolescente',
  'Direito do Consumidor': 'Direito do Consumidor',
  'Direito do Trabalho e Processual do Trabalho': 'Direito do Trabalho',
  'Direito Previdenciário': 'Direito Previdenciário',
  'Direito Previdenciário e de Pessoal': 'Direito Previdenciário',
  'Direito Penal Militar': 'Direito Penal Militar',
  'Direito Processual Penal Militar': 'Direito Processual Penal Militar',
  'Noções de Administração': 'Administração Geral',
  'Administração Geral': 'Administração Geral',
  'Administração (Conhecimentos Específicos)': 'Administração Geral',
  'Administração e Conhecimentos Específicos': 'Administração Geral',
  'Administração Financeira e Orçamentária': 'Administração Financeira e Orçamentária',
  'Noções de Administração Financeira': 'Administração Financeira e Orçamentária',
  'Noções de Arquivologia': 'Arquivologia',
  'Contabilidade (Conhecimentos Específicos)': 'Contabilidade',
  'Contabilidade Geral': 'Contabilidade',
  'Noções de Contabilidade': 'Contabilidade',
  'Contabilidade de Custos': 'Contabilidade de Custos',
  'Contabilidade Avançada': 'Contabilidade',
  'Contabilidade Pública': 'Contabilidade Pública',
  'Auditoria Fiscal': 'Auditoria',
  'Controle Interno (Conhecimentos Específicos)': 'Controle Interno e Auditoria',
  'Tecnologia da Informação (Conhecimentos Específicos)': 'Tecnologia da Informação',
  'Conhecimentos Educacionais': 'Conhecimentos Pedagógicos',
  'Legislação Educacional': 'Legislação Educacional',
  'Atualidades': 'Atualidades',
  // cadernos de polícia (PC-PI, PC-PR, PC-MG, PC-RJ)
  'Raciocínio Lógico-matemático': 'Raciocínio Lógico-Matemático',
  'Raciocínio Lógico Matemático, Estatístico e Contábil': null,
  'Estatística': 'Matemática Financeira e Estatística',
  'Contabilidade Geral': 'Contabilidade',
  'Informática': 'Noções de Informática',
  'Informática Básica': 'Noções de Informática',
  'Conhecimentos Básicos de INFORMÁTICA': 'Noções de Informática',
  'Conhecimentos Básicos de Informática': 'Noções de Informática',
  'Tecnologia e Sistemas de Informação e de Comunicação, Segurança Cibernética e Crimes Digitais': 'Noções de Informática',
  'Direito Penal (incluindo Legislação Penal Extravagante)': null,
  'Direito Processual Penal (incluindo Legislação Processual Penal Extravagante)': 'Direito Processual Penal',
  'Direito Penal Aplicado': 'Direito Penal',
  'Direito Processual Penal Aplicado': 'Direito Processual Penal',
  'Direito Penal e Leis Especiais': null,
  'Noções de Direito Penal': 'Direito Penal',
  'Noções de Direito Processual Penal': 'Direito Processual Penal',
  'Noções de Legislação Penal e Processual Extravagante': 'Legislação Penal Especial',
  'Direitos Humanos': 'Direitos Humanos',
  'Direito Humanos': 'Direitos Humanos',
  'Noções de Direitos Humanos': 'Direitos Humanos',
  'Noções de Criminologia': 'Criminologia',
  'Legislação Institucional da Polícia Civil': 'Legislação Institucional',
  'Legislação Estadual e Institucional': 'Legislação Institucional',
  'Lei Orgânica da Polícia Civil do Estado de Minas Gerais': 'Legislação Institucional',
  'Conhecimentos Regionais (Piauí)': 'História e Geografia do Piauí',
  'Biologia': 'Biologia',
  'Raciocínio Lógico': 'Raciocínio Lógico-Matemático',
  'Direito Penal e Legislação Penal Extravagante': null,
  'Direito Processual Penal e Legislação Processual Penal Extravagante': 'Direito Processual Penal',
  'Legislação Penal e Processual Penal Extravagante': 'Legislação Penal Especial',
  'Lei Orgânica da PCMG': 'Legislação Institucional',
  'Direito Administrativo e Gestão Pública': 'Direito Administrativo',
  'Geografia': 'Geografia',
  'História': 'História',
  'Língua Estrangeira - Inglês': 'Inglês',
  'Sociologia': 'Sociologia',
  'Química': 'Química',
  'Física': 'Física',
  'Geografia e História de Rondônia': 'História e Geografia de Rondônia',
  'História e Geografia do Acre': 'História e Geografia do Acre',
  'História e Geografia do Tocantins': 'História e Geografia do Tocantins',
  // cadernos de PM, guarda e penitenciário (PM-CE, PM-RJ, PM-PB, PM-SP, CBM-RJ, GM, SEJUSP-MG, SEAP-BA, PC-RN)
  'Língua Portuguesa e Interpretação de Texto': 'Língua Portuguesa',
  'Língua Portuguesa e INTERPRETAÇÃO DE TEXTO': 'Língua Portuguesa',
  'Linguagens e Códigos': 'Língua Portuguesa',
  'Língua Estrangeira (Inglês)': 'Inglês',
  'Raciocínio Lógico Matemático': 'Raciocínio Lógico-Matemático',
  'Raciocínio Lógico-Analítico': 'Raciocínio Lógico-Matemático',
  'Noções Básicas de Informática': 'Noções de Informática',
  'Legislação Extravagante': 'Legislação Penal Especial',
  'Legislação Penal e Processual': 'Legislação Penal Especial',
  'Legislação Especial': null,
  'Legislação': null,
  'Direito': null,
  'Conhecimentos Jurídicos': null,
  'Segurança Pública': null,
  'Noções de Administração Pública': null,
  'Direito Constitucional –': 'Direito Constitucional',
  'Direito Penal Militar e Processual Militar': 'Direito Penal Militar',
  'Administração Pública - Ética': null,
  'Atualidades - História do Ceará': 'Atualidades',
  'Conhecimentos de Administração': 'Administração Geral',
  'Criminalística': 'Criminalística',
  // cadernos do AM (PM-AM saúde, CBM-AM, SSP-AM, SEFAZ-AM, ALE-AM)
  'História e Geografia do Amazonas': null,
  'Legislação e SUS': 'Legislação do SUS',
  'Legislação Pertinente ao CBMAM': 'Legislação do Estado do Amazonas',
  'Legislação Específica do Estado do Amazonas': 'Legislação Tributária Estadual',
  'Contabilidade Aplicada ao Setor Público': 'Contabilidade Pública',
  'Raciocínio Lógico e Matemático': 'Raciocínio Lógico-Matemático',
  // técnicos de tribunal e MP (TJDFT, TJ-SE, TJ-AP, TRT-13/16, MP-GO, TJ-SC, TJ-RS, MP-SC, MP-ES, DPE-RO)
  'Legislação Básica': null,
  'Raciocínio Lógico-Quantitativo': 'Raciocínio Lógico-Matemático',
  'Noções de análise de dados e IA': 'Noções de Informática',
  'História, Geografia e Atualidades de Rondônia': 'História e Geografia de Rondônia',
}

// [matéria canônica, assunto, regex]. A ordem importa: a primeira que casa vence.
const R = (m, a, re) => ({ m, a, re })
const REGRAS = [
  // Língua Portuguesa
  R('Língua Portuguesa', 'Crase', /\bcrase|acento grave/i),
  R('Língua Portuguesa', 'Concordância', /concord[âa]ncia/i),
  R('Língua Portuguesa', 'Regência', /reg[êe]ncia/i),
  R('Língua Portuguesa', 'Pontuação', /v[íi]rgula|pontua[çc][ãa]o|ponto e v[íi]rgula|dois-pontos|travess[ãa]o/i),
  R('Língua Portuguesa', 'Colocação pronominal e pronomes', /pronome|pr[óo]clise|[êe]nclise|mes[óo]clise/i),
  R('Língua Portuguesa', 'Tempos e modos verbais', /tempo verbal|forma verbal|modo (subjuntivo|indicativo|imperativo)|voz passiva|locu[çc][ãa]o verbal/i),
  R('Língua Portuguesa', 'Conectivos e coesão', /conectivo|conector|conjun[çc][ãa]o|coes[ãa]o|termo sublinhado|vocábulo destacado|substitu/i),
  R('Língua Portuguesa', 'Classes de palavras e morfologia', /substantivo|adjetivo|adv[ée]rbio|preposi[çc][ãa]o|classe gramatical|forma[çc][ãa]o de palavras|prefixo|sufixo/i),
  R('Língua Portuguesa', 'Sintaxe', /ora[çc][ãa]o|sujeito|predicado|objeto direto|objeto indireto|complemento|adjunto|aposto|vocativo/i),
  R('Língua Portuguesa', 'Semântica e figuras de linguagem', /sentido|significado|sin[ôo]nimo|ant[ôo]nimo|figura|met[áa]fora|ironia|ambiguidade|polissemia|denota|conota/i),
  R('Língua Portuguesa', 'Reescrita e correção gramatical', /reescrit|corre[çc][ãa]o gramatical|norma culta|norma-padr[ãa]o|inadequa/i),
  R('Língua Portuguesa', 'Tipologia e gêneros textuais', /tipo textual|tipologia|g[êe]nero textual|narrativ|descritiv|dissertativ|argumentativ/i),
  R('Língua Portuguesa', 'Interpretação de texto', /texto|autor|frase|trecho|segmento|afirma|infer/i),
  // Raciocínio Lógico / Matemática
  R('Raciocínio Lógico-Matemático', 'Lógica proposicional', /proposi[çc]|nega[çc][ãa]o|equivalente|tabela-verdade|contrapositiva|conectivo l[óo]gico|se .{1,60}, ent[ãa]o/i),
  R('Raciocínio Lógico-Matemático', 'Probabilidade', /probabilidade|sorteio|sortead|ao acaso|aleatoriamente/i),
  R('Raciocínio Lógico-Matemático', 'Análise combinatória', /de quantas maneiras|de quantos modos|anagrama|combina[çc][õo]es|permuta|arranjo|comiss[ãa]o/i),
  R('Raciocínio Lógico-Matemático', 'Porcentagem', /%|por cento|porcentagem|percentual/i),
  R('Raciocínio Lógico-Matemático', 'Razão, proporção e regra de três', /raz[ãa]o|propor[çc]|regra de tr[êe]s|diretamente|inversamente/i),
  R('Raciocínio Lógico-Matemático', 'Sequências e padrões', /sequ[êe]ncia|progress[ãa]o|\btermos?\b|padr[ãa]o/i),
  R('Raciocínio Lógico-Matemático', 'Conjuntos', /conjunto|diagrama|interse[çc]/i),
  R('Raciocínio Lógico-Matemático', 'Geometria', /[áa]rea|per[íi]metro|tri[âa]ngulo|ret[âa]ngulo|c[íi]rculo|quadrado|volume|[âa]ngulo|metros quadrados/i),
  R('Raciocínio Lógico-Matemático', 'Lógica de argumentação', /argumento|conclus[ãa]o|premissa|verdade|mentira|\bmente\b|culpado|\btodos\b|\bnenhum|\balgum/i),
  R('Raciocínio Lógico-Matemático', 'Problemas aritméticos', /.*/),
  // Matemática Financeira e Estatística
  R('Matemática Financeira e Estatística', 'Estatística descritiva', /m[ée]dia|mediana|moda|desvio|vari[âa]ncia|amostra|frequ[êe]ncia|quartil|histograma/i),
  R('Matemática Financeira e Estatística', 'Juros e descontos', /juros|desconto|\bcapital\b|montante|\btaxa\b/i),
  R('Matemática Financeira e Estatística', 'Amortização e fluxo de caixa', /amortiza|presta[çc]|SAC|Price|valor presente|VPL|TIR/i),
  R('Matemática Financeira e Estatística', 'Probabilidade', /probabilidade/i),
  // Direito Constitucional
  R('Direito Constitucional', 'Controle de constitucionalidade', /constitucionalidade|ADI\b|ADPF|ADC\b|controle concentrado|controle difuso|cl[áa]usula de reserva de plen/i),
  R('Direito Constitucional', 'Remédios constitucionais', /habeas|mandado de seguran|mandado de injun|a[çc][ãa]o popular/i),
  R('Direito Constitucional', 'Segurança pública', /seguran[çc]a p[úu]blica|art\. 144|pol[íi]cia (militar|civil|federal|penal)|guarda municipal/i),
  R('Direito Constitucional', 'Processo legislativo', /processo legislativo|emenda constitucional|medida provis[óo]ria|lei complementar|iniciativa|san[çc][ãa]o|veto|promulga/i),
  R('Direito Constitucional', 'Poder Judiciário e funções essenciais', /poder judici[áa]rio|tribunal|STF|STJ|CNJ|minist[ée]rio p[úu]blico|defensoria|advocacia p[úu]blica|magistrad/i),
  R('Direito Constitucional', 'Poder Legislativo', /congresso|senado|c[âa]mara dos deputados|deputad|senador|CPI|comiss[ãa]o parlamentar|tribunal de contas/i),
  R('Direito Constitucional', 'Poder Executivo', /presidente da rep[úu]blica|governador|prefeito|crime de responsabilidade|ministro de estado/i),
  R('Direito Constitucional', 'Organização do Estado', /uni[ãa]o|estados-membros|munic[íi]pio|distrito federal|compet[êe]ncia (privativa|comum|concorrente)|interven[çc][ãa]o|territ[óo]rio/i),
  R('Direito Constitucional', 'Administração pública na Constituição', /servidor|cargo p[úu]blico|concurso p[úu]blico|acumula|estabilidade|art\. 37|teto|militar(es)? dos estados/i),
  R('Direito Constitucional', 'Direitos políticos e nacionalidade', /direitos pol[íi]ticos|elegib|inelegib|alist|nacionalidade|brasileiro nato|naturaliza/i),
  R('Direito Constitucional', 'Direitos sociais', /direitos sociais|trabalhador|sindica|greve|f[ée]rias|sal[áa]rio/i),
  R('Direito Constitucional', 'Ordem social e econômica', /sa[úu]de|educa[çc][ãa]o|previd[êe]ncia|meio ambiente|ind[íi]gena|ordem econ[ôo]mica|fam[íi]lia/i),
  R('Direito Constitucional', 'Direitos e garantias fundamentais', /direito|garantia|liberdade|domic[íi]lio|sigilo|igualdade|pris[ãa]o|tortura|art\. 5/i),
  R('Direito Constitucional', 'Teoria da Constituição', /.*/),
  // Direito Administrativo
  R('Direito Administrativo', 'Improbidade administrativa', /improbidade|8\.429|14\.230/i),
  R('Direito Administrativo', 'Licitações e contratos', /licita|14\.133|preg[ãa]o|contrato administrativo|dispensa|inexigib|concorr[êe]ncia/i),
  R('Direito Administrativo', 'Responsabilidade civil do Estado', /responsabilidade civil|indeniza|art\. 37, ?§ ?6|dano causado/i),
  R('Direito Administrativo', 'Processo administrativo', /processo administrativo|9\.784|recurso administrativo|prescri[çc][ãa]o/i),
  R('Direito Administrativo', 'Agentes públicos', /servidor|agente p[úu]blico|cargo|est[áa]gio probat|estabilidade|disciplinar|demiss|remunera/i),
  R('Direito Administrativo', 'Atos administrativos', /ato administrativo|anula|revoga|convalida|motiva|vinculado|discricion|atributo|presun/i),
  R('Direito Administrativo', 'Poderes administrativos', /poder de pol[íi]cia|poder (hier[áa]rquico|disciplinar|regulamentar)|abuso de poder|desvio de finalidade/i),
  R('Direito Administrativo', 'Organização administrativa', /autarquia|funda[çc][ãa]o|empresa p[úu]blica|sociedade de economia|descentraliza|desconcentra|administra[çc][ãa]o indireta|cons[óo]rcio/i),
  R('Direito Administrativo', 'Serviços públicos', /servi[çc]o p[úu]blico|concess[ãa]o|permiss[ãa]o|parceria/i),
  R('Direito Administrativo', 'Bens públicos e intervenção na propriedade', /bens? p[úu]blicos?|desapropria|tombamento|servid[ãa]o administrativa|requisi[çc][ãa]o/i),
  R('Direito Administrativo', 'Controle da administração', /controle|tribunal de contas|lei de acesso|12\.527|LGPD|13\.709/i),
  R('Direito Administrativo', 'Princípios da administração', /.*/),
  // Direito Penal
  R('Direito Penal', 'Crimes contra a Administração Pública', /peculato|concuss|corrup[çc]|prevarica|advocacia administrativa|desacato|resist[êe]ncia|desobedi|funcion[áa]rio p[úu]blico/i),
  R('Direito Penal', 'Crimes contra o patrimônio', /furto|roubo|extors|estelionato|apropria[çc][ãa]o|recepta|dano\b|latroc/i),
  R('Direito Penal', 'Crimes contra a pessoa', /homic[íi]dio|les[ãa]o corporal|feminic|infantic|aborto|amea[çc]a|sequestro|c[áa]rcere|cal[úu]nia|difama|inj[úu]ria|induzimento/i),
  R('Direito Penal', 'Crimes contra a dignidade sexual', /estupro|dignidade sexual|ass[ée]dio|importuna/i),
  R('Direito Penal', 'Concurso de pessoas e de crimes', /concurso (de pessoas|material|formal)|crime continuado|coautor|part[íi]cipe/i),
  R('Direito Penal', 'Penas e extinção da punibilidade', /\bpenas?\b|regime (fechado|semiaberto|aberto)|dosimetria|prescri|extin[çc][ãa]o da punib|sursis|livramento condicional|\bmulta\b/i),
  R('Direito Penal', 'Excludentes e culpabilidade', /leg[íi]tima defesa|estado de necessidade|estrito cumprimento|exerc[íi]cio regular|culpabilidade|imputab|erro de (tipo|proibi)|coa[çc][ãa]o/i),
  R('Direito Penal', 'Teoria do crime', /tentativa|consuma|dolo|culpa|desist[êe]ncia|arrependimento|crime imposs|nexo|tipicidade|iter criminis/i),
  R('Direito Penal', 'Aplicação da lei penal', /.*/),
  // Processo Penal
  R('Direito Processual Penal', 'Inquérito policial', /inqu[ée]rito|indiciamento|delegado|autoridade policial|notitia/i),
  R('Direito Processual Penal', 'Prisões e medidas cautelares', /pris[ãa]o|flagrante|preventiva|tempor[áa]ria|fian[çc]a|cautelar|liberdade provis|audi[êe]ncia de cust/i),
  R('Direito Processual Penal', 'Provas', /prova|per[íi]cia|cadeia de cust|testemunha|interrogat|busca e apreens|reconhecimento|intercepta/i),
  R('Direito Processual Penal', 'Ação penal', /a[çc][ãa]o penal|den[úu]ncia|queixa|representa[çc][ãa]o|acordo de n[ãa]o persecu|ANPP/i),
  R('Direito Processual Penal', 'Competência, procedimentos e recursos', /compet[êe]ncia|j[úu]ri|procedimento|recurso|apela|habeas|nulidade|cita[çc]|senten/i),
  R('Direito Processual Penal', 'Princípios e aplicação da lei processual', /.*/),
  // Legislação penal especial
  R('Legislação Penal Especial', 'Lei de Drogas', /drogas|11\.343|tr[áa]fico/i),
  R('Legislação Penal Especial', 'Lei Maria da Penha', /maria da penha|11\.340|viol[êe]ncia dom[ée]stica/i),
  R('Legislação Penal Especial', 'Abuso de autoridade', /abuso de autoridade|13\.869/i),
  R('Legislação Penal Especial', 'Estatuto do Desarmamento', /arma de fogo|desarmamento|10\.826/i),
  R('Legislação Penal Especial', 'Crimes hediondos', /hediondo|8\.072/i),
  R('Legislação Penal Especial', 'Organizações criminosas', /organiza[çc][ãa]o criminosa|12\.850|colabora[çc][ãa]o premiada/i),
  R('Legislação Penal Especial', 'Tortura', /tortura|9\.455/i),
  R('Legislação Penal Especial', 'Juizados Especiais Criminais', /9\.099|juizado|menor potencial|transa[çc][ãa]o penal/i),
  R('Legislação Penal Especial', 'Crimes de trânsito', /tr[âa]nsito|9\.503|ve[íi]culo automotor/i),
  R('Legislação Penal Especial', 'Lavagem de dinheiro', /lavagem|9\.613/i),
  R('Legislação Penal Especial', 'Outras leis penais', /.*/),
  // Informática
  R('Noções de Informática', 'Segurança da informação', /v[íi]rus|malware|phishing|ransomware|backup|firewall|criptograf|senha|antiv[íi]rus|spyware|worm/i),
  R('Noções de Informática', 'Planilhas (Excel/Calc)', /excel|planilha|c[ée]lula|calc\b|f[óo]rmula|=SOMA|=SE/i),
  R('Noções de Informática', 'Editores de texto (Word/Writer)', /\bword\b|writer|documento de texto|par[áa]grafo|\bfonte\b/i),
  R('Noções de Informática', 'Internet, navegadores e e-mail', /internet|navegador|chrome|firefox|edge|e-mail|correio eletr[ôo]nico|URL|https?|DNS|protocolo|nuvem|cloud/i),
  R('Noções de Informática', 'Sistemas operacionais', /windows|linux|pasta|arquivo|atalho|teclas?|explorador/i),
  R('Noções de Informática', 'Hardware e conceitos', /.*/),
  // Medicina Legal / Criminologia
  R('Medicina Legal', 'Traumatologia forense', /les[ãa]o|ferida|instrumento|contund|perfur|cortant|projétil|projetil|queimadura|asfixia|enforcamento|afogamento/i),
  R('Medicina Legal', 'Tanatologia', /morte|cad[áa]ver|rigidez|livor|putrefa|necrops|tanato|cronotanato/i),
  R('Medicina Legal', 'Sexologia forense', /sexual|estupro|gravidez|aborto|himen|h[íi]men|conjun[çc][ãa]o carnal/i),
  R('Medicina Legal', 'Antropologia e identificação', /identifica|antropolog|datilosc|arcada|DNA/i),
  R('Medicina Legal', 'Toxicologia e psicopatologia forense', /[áa]lcool|embriaguez|t[óo]xic|droga|imputab|psicopat|dependente/i),
  R('Medicina Legal', 'Perícia e documentos médico-legais', /.*/),
  R('Criminologia', 'Criminologia', /.*/),
  // Administração
  R('Administração Geral', 'Gestão de pessoas', /pessoas|recrutamento|sele[çc][ãa]o|treinamento|desempenho|motiva|lideran[çc]a|clima|cultura organizacional/i),
  R('Administração Geral', 'Planejamento estratégico', /planejamento|estrat[ée]g|SWOT|BSC|balanced|miss[ãa]o|vis[ãa]o/i),
  R('Administração Geral', 'Gestão de processos e qualidade', /processo|qualidade|PDCA|6 sigma|seis sigma|BPM|melhoria cont/i),
  R('Administração Geral', 'Gestão de projetos', /projeto|PMBOK|escopo|cronograma|[áa]gil|scrum/i),
  R('Administração Geral', 'Estrutura organizacional', /estrutura|organograma|departamentaliza|centraliza|matricial/i),
  R('Administração Geral', 'Administração pública', /administra[çc][ãa]o p[úu]blica|burocr|gerencial|governan[çc]a|patrimonialis|New Public/i),
  R('Administração Geral', 'Teorias da administração', /.*/),
  R('Administração Financeira e Orçamentária', 'Orçamento público', /.*/),
  R('Arquivologia', 'Arquivologia', /.*/),
  // Contabilidade
  R('Contabilidade', 'Demonstrações contábeis', /balan[çc]o|DRE|demonstra[çc]|DFC|fluxo de caixa|DMPL|DVA/i),
  R('Contabilidade', 'Estoques e custos', /estoque|PEPS|UEPS|m[ée]dia ponderada|\bcustos?\b/i),
  R('Contabilidade', 'Ativo imobilizado e depreciação', /imobilizado|deprecia|amortiza|exaust|impairment|recuper[áa]vel/i),
  R('Contabilidade', 'Investimentos e consolidação', /equival[êe]ncia|coligada|controlada|consolida|investimento/i),
  R('Contabilidade', 'Escrituração e fatos contábeis', /lan[çc]amento|d[ée]bito|cr[ée]dito|partidas dobradas|escritura|raz[ãa]o|balancete/i),
  R('Contabilidade', 'Análise das demonstrações', /[íi]ndice|liquidez|endividamento|rentabilidade|an[áa]lise/i),
  R('Contabilidade', 'Estrutura conceitual e patrimônio', /.*/),
  R('Contabilidade de Custos', 'Contabilidade de custos', /.*/),
  R('Contabilidade Pública', 'Contabilidade pública', /.*/),
  R('Auditoria', 'Auditoria', /.*/),
  R('Controle Interno e Auditoria', 'Controle interno', /.*/),
  R('Tecnologia da Informação', 'Segurança da informação', /seguran|criptograf|ataque|vulnerab|ISO|27001|27002|firewall|IDS|IPS|malware|autentica/i),
  R('Tecnologia da Informação', 'Redes e infraestrutura', /rede|TCP|IP\b|protocolo|roteador|switch|VPN/i),
  R('Tecnologia da Informação', 'Governança e gestão de TI', /.*/),
  // Direito civil, empresarial, etc.
  R('Direito Civil', 'Direito Civil', /.*/),
  R('Direito Processual Civil', 'Direito Processual Civil', /.*/),
  R('Direito Empresarial', 'Direito Empresarial', /.*/),
  R('Direito Tributário', 'Direito Tributário', /.*/),
  R('Direito Financeiro', 'Direito Financeiro', /.*/),
  R('Legislação Tributária Estadual', 'ICMS e legislação estadual', /.*/),
  R('Direito Ambiental', 'Direito Ambiental', /.*/),
  R('Direito Eleitoral', 'Direito Eleitoral', /.*/),
  R('Direitos Humanos', 'Direitos Humanos', /.*/),
  R('Direito da Criança e do Adolescente', 'ECA', /.*/),
  R('Direito do Consumidor', 'Código de Defesa do Consumidor', /.*/),
  R('Direito do Trabalho', 'Direito do Trabalho', /.*/),
  R('Direito Previdenciário', 'Direito Previdenciário', /.*/),
  R('Direito Penal Militar', 'Código Penal Militar', /.*/),
  R('Direito Processual Penal Militar', 'Código de Processo Penal Militar', /.*/),
  R('Legislação Institucional', 'Legislação institucional', /.*/),
  R('Legislação do Estado do Amazonas', 'Legislação estadual do Amazonas', /.*/),
  R('Conhecimentos Pedagógicos', 'Conhecimentos pedagógicos', /.*/),
  R('Legislação Educacional', 'Legislação educacional', /.*/),
  R('Atualidades', 'Atualidades', /.*/),
  R('Legislação Estadual', 'Legislação estadual do certame', /.*/),
  // Regionais
  R('História do Amazonas', 'Cabanagem', /cabanag/i),
  R('História do Amazonas', 'Ciclo da borracha', /borracha|seringa|belle [ée]poque|teatro amazonas/i),
  R('História do Amazonas', 'Zona Franca de Manaus', /zona franca|ZFM|SUFRAMA/i),
  R('História do Amazonas', 'Colonização e período colonial', /coloniza|portugu|jesu[íi]ta|miss[ãa]o religiosa|drogas do sert|diret[óo]rio|pombal|capitania|\bfortes?\b/i),
  R('História do Amazonas', 'Povos indígenas', /ind[íi]gena|povos origin|\bmana[óo]s\b|\bmuras?\b|ajuricaba/i),
  R('História do Amazonas', 'Amazonas republicano e contemporâneo', /.*/),
  R('Geografia do Amazonas', 'Clima e vegetação', /clim[áa]|chuva|floresta|vegeta|desmatamento|queimada|biodivers/i),
  R('Geografia do Amazonas', 'Economia', /econom|ind[úu]stria|\bpolo\b|agropecu|minera|\bg[áa]s\b|petr[óo]leo|pesca|extrativ/i),
  R('Geografia do Amazonas', 'População e urbanização', /popula|urbaniza|munic[íi]pios?\b|metropolitan|migra/i),
  R('Geografia do Amazonas', 'Hidrografia', /bacia hidrogr|\bcheias?\b|vazante|igarap|encontro das [áa]guas|navegab|hidrovi|potencial hidr/i),
  R('Geografia do Amazonas', 'Território e fronteiras', /.*/),
  R('História e Geografia de Rondônia', 'História e Geografia de Rondônia', /.*/),
  R('História e Geografia do Acre', 'História e Geografia do Acre', /.*/),
  R('História e Geografia do Tocantins', 'História e Geografia do Tocantins', /.*/),
  R('História e Geografia do Piauí', 'História e Geografia do Piauí', /.*/),
  R('Biologia', 'Biologia', /.*/),
  R('Geografia', 'Geografia', /.*/),
  R('História', 'História', /.*/),
  R('Inglês', 'Inglês', /.*/),
  R('Sociologia', 'Sociologia', /.*/),
  R('Química', 'Química', /.*/),
  R('Física', 'Física', /.*/),
]

/** Para matéria composta, quais matérias canônicas podem receber a questão. */
const COMPOSTA = {
  'Noções de Direito Penal e Processual Penal': ['Legislação Penal Especial', 'Direito Processual Penal', 'Direito Penal'],
  'Direito Penal e Processual Penal': ['Legislação Penal Especial', 'Direito Processual Penal', 'Direito Penal'],
  'Geografia e História do Amazonas': ['História do Amazonas', 'Geografia do Amazonas'],
  'História e Geografia do Amazonas': ['História do Amazonas', 'Geografia do Amazonas'],
  'Raciocínio Lógico Matemático, Estatístico e Contábil': ['Contabilidade', 'Matemática Financeira e Estatística', 'Raciocínio Lógico-Matemático'],
  'Direito Penal (incluindo Legislação Penal Extravagante)': ['Legislação Penal Especial', 'Direito Penal'],
  'Direito Penal e Leis Especiais': ['Legislação Penal Especial', 'Direito Penal'],
  'Direito Penal e Legislação Penal Extravagante': ['Legislação Penal Especial', 'Direito Penal'],
  'Direito Civil e Processual Civil': ['Direito Processual Civil', 'Direito Civil'],
  'Direito Civil e Empresarial': ['Direito Empresarial', 'Direito Civil'],
  'Direito Tributário e Financeiro': ['Direito Financeiro', 'Direito Tributário'],
  'Direito Financeiro e Tributário': ['Direito Financeiro', 'Direito Tributário'],
}

/** Pistas de matéria para cadernos que só dizem "Conhecimentos Gerais", "Noções de Direito"... */
const PISTAS = [
  ['Legislação Institucional', /Diretriz PM|Procedimento Operacional Padr|NORSOP|PMESP|Pol[íi]cia Militar do Estado de S[ãa]o Paulo|I-\d+-PM|Regulamento Disciplinar/i],
  ['Legislação Penal Especial', /11\.343|11\.340|13\.869|10\.826|8\.072|12\.850|9\.455|9\.613|9\.099|abuso de autoridade|lei de drogas|maria da penha|desarmamento|hediondo|organiza[çc][ãa]o criminosa/i],
  ['Direito Processual Penal', /inqu[ée]rito|pris[ãa]o (em flagrante|preventiva|tempor)|flagrante|a[çc][ãa]o penal|den[úu]ncia|C[óo]digo de Processo Penal|\bCPP\b|audi[êe]ncia de cust/i],
  ['Direito Penal', /C[óo]digo Penal|\bcrime\b|furto|roubo|homic[íi]dio|peculato|concuss|leg[íi]tima defesa|pena de/i],
  ['Direito Administrativo', /improbidade|licita|ato administrativo|servidor p[úu]blico|administra[çc][ãa]o p[úu]blica|autarquia|poder de pol[íi]cia|8\.112|14\.133|9\.784|agente p[úu]blico/i],
  ['Direito Constitucional', /Constitui[çc][ãa]o|constitucional|CRFB|CF\/88|direitos fundamentais|emenda|habeas|mandado de seguran/i],
  ['Direito Tributário', /tribut|imposto|ICMS|IPVA|ITCMD|taxa|contribui[çc][ãa]o de melhoria|lan[çc]amento tribut/i],
  ['Direito Civil', /C[óo]digo Civil|contrato|obriga[çc]|posse|propriedade|sucess|casamento|uni[ãa]o est[áa]vel|prescri[çc][ãa]o civil/i],
  ['Direito Ambiental', /ambiental|meio ambiente|SNUC|licenciamento|9\.605/i],
  ['Direitos Humanos', /direitos humanos|conven[çc][ãa]o americana|pacto de s[ãa]o jos[ée]|declara[çc][ãa]o universal/i],
  ['Direito Processual Civil', /tutela provis|tutela de urg|\bcitad[oa]|contesta[çc][ãa]o|revelia|C[óo]digo de Processo Civil|\bCPC\b|peti[çc][ãa]o inicial|cumprimento de senten|a[çc][ãa]o de cobran/i],
  ['Direito Processual Penal', /absolvi[çc][ãa]o sum|pron[úu]ncia|tribunal do j[úu]ri|crimes dolosos contra a vida/i],
  ['Direito Constitucional', /processo legislativo|lei org[âa]nica municipal|Tribunal de Contas|presta[çc][ãa]o de contas|desembargador|Tribunal de Justi[çc]a/i],
  ['Legislação do Estado do Amazonas', /Estado do Amazonas|Amazonas/i],
  ['Legislação Estadual', /Lei Org[âa]nica da|Estado de (Rond[ôo]nia|Roraima|Tocantins|Acre|Amap[áa]|Par[áa])|estadual|Procurador do Estado|Defensoria P[úu]blica do Estado/i],
  ['Direito Administrativo', /servidora?|cargo|aposentad|licen[çc]a|est[áa]vel|readapta/i],
  ['Contabilidade de Custos', /\bcustos?\b|ponto de equil[íi]brio|margem de contribui/i],
  ['Administração Geral', /gest[ãa]o|administra[çc][ãa]o|planejamento|organiza[çc][õo]es|projeto|recrutamento|lideran[çc]a|colaboradores|estrat[ée]g|qualidade|estoque|log[íi]stica|compras/i],
  ['Administração Geral', /gerente|accountability|descentraliza|governo eletr|terceiro setor|arranjo f[íi]sico|desempenho|engajamento|corrup[çc][ãa]o|pol[íi]ticas p[úu]blicas|fun[çc][õo]es administrativas|presidente de uma funda/i],
  ['Direito Empresarial', /nota promiss|protesto|t[íi]tulo de cr[ée]dito|duplicata|cheque|fal[êe]ncia|recupera[çc][ãa]o judicial|sociedade an[ôo]nima|S\/A\b/i],
  ['Direito Civil', /anal[óo]gica|Lei de Introdu|LINDB|v[íi]cio da incompet/i],
  ['Auditoria', /auditor/i],
  ['Matemática Financeira e Estatística', /tabela|m[ée]dia|mediana|desvio|probabilidade|juros/i],
  ['Língua Portuguesa', /texto|frase|ora[çc][õo]es|segmento|vocábulo|palavra|l[íi]ngua (falada|escrita)|linguagem/i],
  ['Atualidades', /.*/],
]

const NORMALIZA_MATERIA_GERAL = new Set([
  'Direito e Legislação Específica', 'Conhecimentos Gerais', 'Conhecimentos Específicos',
  'Noções de Direito', 'Conhecimentos Básicos', 'Legislação e Noções de Direito', 'Legislação Específica',
  'Direito Constitucional, Administrativo e Tributário',
  'Legislação Especial', 'Legislação', 'Direito', 'Conhecimentos Jurídicos', 'Segurança Pública',
  'Noções de Administração Pública', 'Administração Pública - Ética', 'Legislação Básica', 'Legislação Específica',
])

function classificar(q) {
  const texto = q.enunciado + ' ' + q.alternativas.join(' ')
  let candidatas
  if (q.materia in MATERIA && MATERIA[q.materia]) candidatas = [MATERIA[q.materia]]
  else if (COMPOSTA[q.materia]) candidatas = COMPOSTA[q.materia]
  else if (NORMALIZA_MATERIA_GERAL.has(q.materia) || !(q.materia in MATERIA)) {
    const pista = PISTAS.find(([, re]) => re.test(texto))
    candidatas = [pista[0]]
    // sem pista de Direito, tenta as matérias de conhecimentos gerais pelas regras regionais
    if (pista[0] === 'Atualidades') {
      const regional = REGRAS.find((r) => ['História do Amazonas', 'Geografia do Amazonas'].includes(r.m)
        && r.re.source !== '.*' && r.re.test(texto))
      if (regional) candidatas = [regional.m]
    }
  } else candidatas = [q.materia]
  for (const m of candidatas) {
    // nas compostas, só aceita a regra genérica (.*) da última candidata
    for (const r of REGRAS.filter((x) => x.m === m)) {
      const generica = r.re.source === '.*'
      if (generica && m !== candidatas.at(-1)) continue
      if (r.re.test(texto)) return { materia: m, assunto: generica && candidatas.length > 1 ? r.a : r.a }
    }
  }
  return { materia: candidatas.at(-1), assunto: 'Diversos' }
}

function meta(fundamento) {
  // "Prova oficial PC-AM 2022 (FGV) — Investigador de Polícia"
  const m = /^Prova oficial (\S+)(?: (\d{4}))? \(([^)]+)\) — (.+)$/.exec(fundamento ?? '')
  if (!m) return {}
  return { orgao: m[1], ano: m[2] ? Number(m[2]) : undefined, cargo: m[4].trim() }
}

const seed = JSON.parse(readFileSync(arq, 'utf8'))
const alvo = seed.filter((q) => q.origem === 'PROVA' && !(q.assunto ?? '').trim())
const porMateria = {}
let diversos = 0
for (const q of alvo) {
  const c = classificar(q)
  const k = `${c.materia} / ${c.assunto}`
  porMateria[k] = (porMateria[k] ?? 0) + 1
  if (c.assunto === 'Diversos') diversos++
  if (process.argv[2] === 'gravar') {
    const md = meta(q.fundamento)
    q.materia = c.materia
    q.assunto = c.assunto
    if (md.orgao && !q.orgao) q.orgao = md.orgao
    if (md.cargo && !q.cargo) q.cargo = md.cargo
    if (md.ano && !q.ano) q.ano = md.ano
  }
}
console.log(`questões de prova sem assunto: ${alvo.length} · caíram em "Diversos": ${diversos}`)
for (const [k, n] of Object.entries(porMateria).sort((a, b) => b[1] - a[1])) console.log(String(n).padStart(4), k)
if (process.argv[2] === 'gravar') {
  writeFileSync(arq, JSON.stringify(seed, null, 2))
  console.log('gravado em', arq)
}
if (process.argv[2] === 'amostra') {
  const [m, a] = process.argv[3].split(' / ')
  for (const q of alvo.filter((x) => { const c = classificar(x); return c.materia === m && c.assunto === a }).slice(0, Number(process.argv[4] ?? 6)))
    console.log(`[${q.materia} | ${q.fundamento}]\n  ${q.enunciado.replace(/\s+/g, ' ').slice(0, 220)}\n`)
}
