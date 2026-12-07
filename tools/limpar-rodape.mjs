// Remove o rodapé/cabeçalho do caderno que a extração do PDF grudou nas alternativas das
// questões de PROVA do seed-extra. Ex.: "...é imprescritível. POLÍCIA CIVIL DO ESTADO DO AMAZONAS -
// 2021 FGV Escrivão de Polícia – 4ª Classe Tipo Branca – Página 12".
// Às vezes vem junto o começo da questão seguinte ("Atenção! Use o texto a seguir...", "Texto 2",
// tabelas): tudo a partir do primeiro marcador é cortado.
//
//   node tools/limpar-rodape.mjs relatorio [n]   mostra exemplos sem gravar
//   node tools/limpar-rodape.mjs gravar          grava no seed-extra
//
// Não toca no enunciado (mudaria o hash que identifica a questão no banco).
import { readFileSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const raiz = join(dirname(fileURLToPath(import.meta.url)), '..')
const arq = join(raiz, 'backend/src/main/resources/seed-extra.json')
const seed = JSON.parse(readFileSync(arq, 'utf8'))

const MAIUSC = 'A-ZÁÉÍÓÚÂÊÔÃÕÇÀ'
const MARCADORES = [
  // cabeçalho institucional em caixa alta: 3+ palavras seguidas ("POLÍCIA CIVIL DO ESTADO ...")
  new RegExp(`\\s[${MAIUSC}]{3,}(?:[ -]+(?:[${MAIUSC}]{2,}|DE|DO|DA|DOS|DAS|E|-)){2,}`),
  /\s(?:Caderno|Tipo) (?:Branca|Amarela|Azul|Verde|Rosa|Cinza|[0-9])\b/,
  /\sP[áa]gina \d+/,
  /\sAten[çc][ãa]o!/,
  // cabeçalho em caixa mista: "... Tribunal de Justiça do Estado do Tocantins FGV Conhecimento ..."
  /(?<=[.;:)?!”"\d])\s+[^.;]{3,160}?\sFGV\b/,
  /\sTCE ?-?[A-Z]{2}\s*[–-]/,
  // só "Texto 2" com maiúscula (título do próximo texto); "citado no texto 1" é da alternativa
  /\sTexto \d+\b/,
  /\s(?:Tribunal de Justi[çc]a|Defensoria P[úu]blica|Procuradoria-Geral|Assembleia Legislativa|Tribunal de Contas|Secretaria de Estado) [^.;]{0,60}?(?:–|-) ?\d{4}\b/,
]

function limpar(alt) {
  let corte = alt.length
  for (const re of MARCADORES) {
    const m = re.exec(alt)
    if (m && m.index < corte) corte = m.index
  }
  if (corte === alt.length) return alt
  const novo = alt.slice(0, corte).trim()
  // se sobrar quase nada, a "alternativa" era só o marcador: melhor não mexer
  if (novo.length < 1) return alt
  // o rodapé gruda DEPOIS do fim da alternativa (";" ou "."): corte que deixa a frase no meio
  // ("Compete ao" + "TÉCNICO DE NÍVEL SUPERIOR ou TECNÓLOGO ...") é falso positivo
  if (!/[.;:!?)”"\d]$/.test(novo) && /[.;:!?)”"]$/.test(alt.trim())) return alt
  return novo
}

let questoes = 0
let alternativas = 0
const exemplos = []
for (const q of seed) {
  if (q.origem !== 'PROVA') continue
  let mudou = false
  const maiorOutras = (k) => Math.max(1, ...q.alternativas.filter((_, j) => j !== k).map((x) => x.length))
  const novas = q.alternativas.map((a, k) => {
    let b = limpar(a)
    // última alternativa engoliu a tabela/texto da questão seguinte: corta no fim da 1ª frase
    if (k === q.alternativas.length - 1 && b.length > 250 && b.length > 2.5 * maiorOutras(k)) {
      const m = /[.;]\s+(?=[A-ZÀ-Ö])/.exec(b)
      if (m) b = b.slice(0, m.index + 1)
    }
    if (b !== a) { alternativas++; mudou = true; exemplos.push([a, b]) }
    return b
  })
  if (mudou) {
    questoes++
    if (process.argv[2] === 'gravar') q.alternativas = novas
  }
}
console.log(`questões: ${questoes} · alternativas limpas: ${alternativas}`)
for (const [a, b] of exemplos.slice(0, Number(process.argv[3] ?? 8))) {
  console.log(`\n- ${a.slice(0, 200)}\n+ ${b.slice(0, 200)}`)
}
if (process.argv[2] === 'gravar') {
  writeFileSync(arq, JSON.stringify(seed, null, 2))
  console.log('gravado em', arq)
}
