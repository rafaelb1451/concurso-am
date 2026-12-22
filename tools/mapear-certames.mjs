// Soma etiquetas de certame a questões de outras provas cujo conteúdo cai no edital do certame.
//
// Ex.: questão FGV de Direito Penal da PC-RJ também serve para quem estuda para a PC-AM. Os
// seeds só inserem, então a etiqueta extra vai para backend/src/main/resources/seed-certames.json,
// aplicado em todo boot pelo CertameLoader (acrescenta `concursos` e tira o que estiver em `remover`).
//
//   node tools/mapear-certames.mjs          -> grava o arquivo e mostra a contagem por certame
//   node tools/mapear-certames.mjs --seco   -> só mostra a contagem
//
// Critério: matéria que consta do edital e, para PM-AM e PC-AM, a mesma banca (FGV).
// Questões desativadas e matérias fora do edital ficam de fora.
import { readFileSync, writeFileSync } from 'node:fs'
import { join, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
import { questoesDoBanco, comentariosEscritos, hashDe } from './comentarios.mjs'

const raiz = join(dirname(fileURLToPath(import.meta.url)), '..')
const saida = join(raiz, 'backend/src/main/resources/seed-certames.json')

// Matérias do edital de cada certame (nomes como estão no banco, já unificados).
const EDITAIS = {
  'PC-AM': {
    bancas: ['FGV'],
    uf: 'AM',
    materias: [
      'Língua Portuguesa', 'Raciocínio Lógico-Matemático', 'Noções de Informática',
      'Direito Constitucional', 'Direito Administrativo', 'Direito Penal', 'Direito Processual Penal',
      'Legislação Penal Especial', 'Direitos Humanos',
      'Medicina Legal', 'Criminologia',
    ],
  },
  'PM-AM': {
    bancas: ['FGV'],
    uf: 'AM',
    materias: [
      'Língua Portuguesa', 'Raciocínio Lógico-Matemático', 'Noções de Informática',
      'Direito Constitucional', 'Direitos Humanos', 'Direito Penal', 'Direito Penal Militar',
      'Direito Processual Penal Militar', 'História do Amazonas', 'Geografia do Amazonas',
    ],
  },
  // CREA-AM (banca ACCESS): conhecimentos gerais do edital. Questões da ACCESS são raras;
  // aceita qualquer banca, porque o conteúdo de Português, RLM, Informática e Administrativo
  // é o mesmo. A legislação profissional vem das provas de conselhos (lote crea-normas).
  'CREA-AM': {
    bancas: null,
    uf: 'AM',
    materias: [
      'Língua Portuguesa', 'Raciocínio Lógico-Matemático', 'Noções de Informática', 'Direito Administrativo',
    ],
  },
}

// ---------------------------------------------------------------------------------------------
// Demais certames (01/12/2026). Só matérias de conteúdo NACIONAL (Português, RLM, Informática,
// Constitucional, Administrativo, Penal, Processo Penal, SUS...). Legislação institucional ou
// estadual, história e geografia regionais NUNCA vêm de outro certame: essas só existem com a
// etiqueta própria. Além disso, questão de matéria jurídica que cite outro Estado (lei estadual,
// polícia de outro Estado, RPPS de outro município) fica de fora — ver citaOutroEstado().
const BASICO = ['Língua Portuguesa', 'Raciocínio Lógico-Matemático', 'Noções de Informática']
const JURIDICO = ['Direito Constitucional', 'Direito Administrativo']
const POLICIAL = ['Direito Penal', 'Direito Processual Penal',
  'Legislação Penal Especial', 'Direitos Humanos']
const PERICIAL = ['Medicina Legal']
const MILITAR = ['Direito Penal Militar', 'Direito Processual Penal Militar']
const PREVIDENCIA = ['Direito Previdenciário']
const FAZENDA = ['Direito Tributário', 'Direito Financeiro', 'Contabilidade',
  'Administração Financeira e Orçamentária', 'Matemática Financeira e Estatística']
const EDUCACAO = ['Conhecimentos Pedagógicos', 'Legislação Educacional']
const SAUDE = ['Legislação do SUS']

const nacional = (uf, ...grupos) => ({ bancas: null, uf, materias: grupos.flat() })
Object.assign(EDITAIS, {
  'PC-AC': nacional('AC', BASICO, JURIDICO, POLICIAL, PERICIAL, 'Criminologia'),
  'PC-PA': nacional('PA', BASICO, JURIDICO, POLICIAL, PERICIAL, 'Criminologia'),
  'PC-TO': nacional('TO', BASICO, JURIDICO, POLICIAL, PERICIAL, 'Criminologia'),
  'POLITEC-RO': nacional('RO', BASICO, JURIDICO, POLICIAL, PERICIAL, 'Criminologia'),
  'PM-AC': nacional('AC', BASICO, JURIDICO, POLICIAL, MILITAR),
  'PM-RR': nacional('RR', BASICO, JURIDICO, POLICIAL, MILITAR),
  'PM-RR-SOLDADO': nacional('RR', BASICO, JURIDICO, POLICIAL, MILITAR),
  'TJ-AM': nacional('AM', BASICO, JURIDICO, 'Direito Civil', 'Direito Processual Civil', 'Direito Penal',
    'Direito Processual Penal'),
  'TJ-AP': nacional('AP', BASICO, JURIDICO, 'Direito Civil', 'Direito Processual Civil', PREVIDENCIA),
  'DPE-AM': nacional('AM', BASICO, JURIDICO, 'Administração Geral'),
  // Cargos de TI (15/12/2026): só a matéria de TI vem de outras provas, para o certame não ganhar
  // volume falso com Português e Direito. Programa a conferir no edital quando sair.
  'DPE-AM-TI': nacional('AM', 'Tecnologia da Informação'),
  'TRF4-TI': nacional('BR', 'Tecnologia da Informação'),
  'MANAUSPREV': nacional('AM', BASICO, JURIDICO, PREVIDENCIA,
    'Matemática Financeira e Estatística'),
  'IPAM-PORTO-VELHO': nacional('RO', BASICO, JURIDICO, PREVIDENCIA),
  'ITERPA': nacional('PA', BASICO, JURIDICO, 'Direito Agrário', 'Direito Ambiental', 'Direito Civil'),
  'ALEPA': nacional('PA', BASICO, JURIDICO),
  'SEDUC-AM': nacional('AM', BASICO, JURIDICO, EDUCACAO),
  'SEDUC-PA': nacional('PA', BASICO, JURIDICO, EDUCACAO),
  'SEDUC-TO': nacional('TO', BASICO, JURIDICO, EDUCACAO),
  'SEFAZ-AC': nacional('AC', BASICO, JURIDICO, FAZENDA),
  'SEFAZ-PA': nacional('PA', BASICO, JURIDICO, FAZENDA),
  'SAUDE-AP': nacional('AP', BASICO, SAUDE),
  'SESACRE': nacional('AC', BASICO, SAUDE),
  'SESAU-RO': nacional('RO', BASICO, SAUDE),
  'SESPA-PA': nacional('PA', BASICO, SAUDE),
  'SUSAM-AM': nacional('AM', BASICO, SAUDE),
  // Federais (Cebraspe). 'BR': nenhum Estado é "o próprio", então toda questão jurídica que
  // cite um Estado específico fica de fora.
  // Só entram questões já comentadas: as que ganharem comentário entram na próxima rodada.
  'PF': { ...nacional('BR', BASICO, JURIDICO, POLICIAL, 'Contabilidade', 'Matemática Financeira e Estatística'), soComentadas: true },
  'PRF': { ...nacional('BR', BASICO, JURIDICO, POLICIAL, 'Física', 'Inglês', 'Legislação de Trânsito'), soComentadas: true },
  // ANPD (Cebraspe), Edital nº 1 de 18/12/2026: básicos = Português, Ética Pública, Regulação, Direito Administrativo e
  // Proteção de Dados; específicos por formação (Direito, Dados e Regulação, Qualquer Formação, TI). Não há Inglês nem
  // Raciocínio Lógico no edital. As matérias 'Proteção de Dados Pessoais (LGPD)' e 'Regulação e Agências Reguladoras'
  // entram só pela etiqueta própria (concursos: ["ANPD"]) dos lotes autorais C/E.
  'ANPD': { ...nacional('BR', 'Língua Portuguesa', 'Ética Profissional', JURIDICO, 'Tecnologia da Informação'), soComentadas: true },
})

// Nomes que amarram a questão a um Estado. Distrito Federal fica de fora: aparece em questão de
// federação. Matérias básicas (texto de Português, enunciado de RLM) não passam pelo filtro.
const ESTADOS = {
  AM: ['Amazonas', 'Manaus', 'amazonense', 'PMAM', 'PCAM'],
  RR: ['Roraima', 'Boa Vista', 'roraimense'],
  AC: ['Acre', 'Rio Branco', 'acreano', 'acriano'],
  PA: ['Pará', 'Belém', 'paraense'],
  TO: ['Tocantins', 'Palmas', 'tocantinense'],
  RO: ['Rondônia', 'Porto Velho', 'rondoniense'],
  AP: ['Amapá', 'Macapá', 'amapaense'],
  OUTROS: ['Piauí', 'Paraná', 'Minas Gerais', 'Rio de Janeiro', 'São Paulo', 'Mato Grosso', 'Goiás',
    'Bahia', 'Pernambuco', 'Ceará', 'Maranhão', 'Santa Catarina', 'Rio Grande do Sul',
    'Rio Grande do Norte', 'Espírito Santo', 'Paraíba', 'Alagoas', 'Sergipe', 'PMERJ', 'PCERJ',
    'PMESP', 'PCPR', 'PCMG', 'fluminense', 'paulista', 'mineiro', 'paranaense'],
}
const reEstado = Object.fromEntries(Object.entries(ESTADOS).map(([uf, nomes]) =>
  [uf, new RegExp(`(?<![\\p{L}])(${nomes.join('|')})(?![\\p{L}])`, 'u')]))
function citaOutroEstado(q, uf) {
  if (BASICO.includes(q.materia)) return false
  const texto = [q.assunto, q.enunciado, ...(q.alternativas || []), q.explicacao || ''].join(' ')
  return Object.entries(reEstado).some(([sigla, re]) => sigla !== uf && re.test(texto))
}

const seco = process.argv.includes('--seco')
const comentadas = comentariosEscritos()
const banco = [...questoesDoBanco().entries()]
// Questões reclassificadas (backend/revisoes/reclassificar.json) podem ter ganho etiqueta pela
// matéria errada; para elas a etiqueta derivada que não vale mais vai em `remover`.
const { reclassificacoes } = await import('./reclassificar.mjs')
const extra = JSON.parse(readFileSync(join(raiz, 'backend/src/main/resources/seed-extra.json'), 'utf8'))
const reclassificadas = new Set(reclassificacoes(extra).map((r) => hashDe(extra[r.i].enunciado)))
// Lotes de ampliação (índice >= 13399 do seed-extra): lista vazia não quer dizer "PM-AM e PC-AM", embora o
// importador use esse padrão. Física ou Direito Agrário contavam como matéria da PM-AM. Nesses lotes, PM-AM e PC-AM
// só ficam em matéria que já era do certame; o que não serve a nenhum certame leva BANCO-GERAL.
const INICIO_AMPLIACAO = 13399
const ampliacao = new Set(extra.slice(INICIO_AMPLIACAO).map((q) => hashDe(q.enunciado)))
const PROPRIOS = ['PM-AM', 'PC-AM']
const MINIMO_POR_MATERIA = 10 // o mesmo do EditalTopicosSync: abaixo disso é ruído de etiqueta
const contagem = {}
for (const [hash, q] of banco) {
  if (ampliacao.has(hash)) continue
  for (const c of q.concursos && q.concursos.length ? q.concursos : PROPRIOS) {
    if (PROPRIOS.includes(c)) contagem[`${c}|${q.materia}`] = (contagem[`${c}|${q.materia}`] || 0) + 1
  }
}
const ehDoCertame = (c, materia) => EDITAIS[c].materias.includes(materia) || contagem[`${c}|${materia}`] >= MINIMO_POR_MATERIA

// Prova do próprio órgão para outro cargo: as questões de SUS da PM-AM 2022 são do quadro de saúde, e o certame é o de
// Soldado. Elas continuam nos certames de saúde.
const FORA_DO_CARGO = { 'PM-AM': ['Legislação do SUS'] }
const etiquetas = []
const antes = {}
const depois = {}
for (const [hash, q] of banco) {
  const vazia = !(q.concursos && q.concursos.length)
  const importados = vazia ? PROPRIOS : q.concursos
  const nova = ampliacao.has(hash)
  const doCargo = (c) => !FORA_DO_CARGO[c]?.includes(q.materia)
  const atuais = !nova ? importados.filter(doCargo) : vazia ? []
    : importados.filter((c) => doCargo(c) && (!PROPRIOS.includes(c) || ehDoCertame(c, q.materia)))
  for (const c of atuais) antes[c] = (antes[c] || 0) + 1
  const novos = []
  for (const [cert, ed] of Object.entries(EDITAIS)) {
    if (atuais.includes(cert) || FORA_DO_CARGO[cert]?.includes(q.materia)) continue
    if (ed.bancas && !ed.bancas.includes(q.banca)) continue
    if (!ed.materias.includes(q.materia)) continue
    if (ed.uf && citaOutroEstado(q, ed.uf)) continue
    if (ed.soComentadas && !q.explicacao && !comentadas.has(hash)) continue
    novos.push(cert)
  }
  if (nova && !atuais.length && !novos.length) novos.push('BANCO-GERAL')
  for (const c of [...atuais, ...novos]) depois[c] = (depois[c] || 0) + 1
  const remover = reclassificadas.has(hash)
    ? Object.keys(EDITAIS).filter((c) => !atuais.includes(c) && !novos.includes(c))
    : importados.filter((c) => !atuais.includes(c) && !novos.includes(c))
  if (novos.length || remover.length) etiquetas.push({ hash, concursos: novos, ...(remover.length ? { remover } : {}) })
}

for (const cert of Object.keys(EDITAIS)) {
  console.log(`${cert.padEnd(17)} ${String(antes[cert] || 0).padStart(5)} -> ${String(depois[cert] || 0).padStart(5)}`)
}
console.log(`${etiquetas.length} questões ganham etiqueta`)
if (!seco) {
  writeFileSync(saida, JSON.stringify(etiquetas) + '\n')
  console.log(`gravado: ${saida}`)
}
