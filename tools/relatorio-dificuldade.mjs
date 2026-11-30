// Relatório de "pistas" que deixam uma questão fácil demais.
//
//   node tools/relatorio-dificuldade.mjs [arquivo.json ...]
//
// Sem argumentos, analisa o seed-completo.json e o seed-extra.json. Para cada arquivo mostra:
//   - quantas questões têm a alternativa correta como a MAIS LONGA (o esperado ao acaso é ~20%);
//   - distribuição do gabarito (A–E) e da dificuldade declarada;
//   - questões com menos de 5 alternativas;
//   - as piores pistas (correta ≥ 1,5x maior que o maior distrator), para revisão manual.
//
// Use também para validar um lote novo ANTES de consolidar: o lote deve ter < 25% de
// "correta mais longa" e gabarito equilibrado.
import { existsSync, readFileSync } from 'node:fs'
import { createHash } from 'node:crypto'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const raiz = join(dirname(fileURLToPath(import.meta.url)), '..')
const padrao = [
  join(raiz, 'backend/src/main/resources/seed-completo.json'),
  join(raiz, 'backend/src/main/resources/seed-extra.json'),
]
const arquivos = process.argv.length > 2 ? process.argv.slice(2) : padrao
let falhou = false

// Sem argumentos, mede o banco como o aluno o vê: com as revisões do seed-revisoes.json
// aplicadas (RevisaoLoader) e sem as questões tiradas de circulação (ativa = false).
const revisoes = new Map()
const foraDeCirculacao = new Set()
const arquivoRevisoes = join(raiz, 'backend/src/main/resources/seed-revisoes.json')
if (process.argv.length <= 2 && existsSync(arquivoRevisoes)) {
  for (const r of JSON.parse(readFileSync(arquivoRevisoes, 'utf8'))) {
    if (r.ativa === false) foraDeCirculacao.add(r.hash)
    else if (r.alternativas) revisoes.set(r.hash, r.alternativas)
  }
}

function hashDe(enunciado) {
  const t = enunciado.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase()
    .replace(/[^a-z0-9 ]/g, ' ').replace(/\s+/g, ' ').trim()
  return createHash('sha256').update(t, 'utf8').digest().subarray(0, 16).toString('hex')
}

for (const arquivo of arquivos) {
  const questoes = []
  for (const q of JSON.parse(readFileSync(arquivo, 'utf8'))) {
    if (!revisoes.size && !foraDeCirculacao.size) {
      questoes.push(q)
      continue
    }
    const h = hashDe(q.enunciado)
    if (foraDeCirculacao.has(h)) continue
    questoes.push(revisoes.has(h) ? { ...q, alternativas: revisoes.get(h) } : q)
  }
  if (revisoes.size || foraDeCirculacao.size) {
    console.log(`\n(revisões aplicadas: ${revisoes.size}; fora de circulação: ${foraDeCirculacao.size})`)
  }
  let mais = 0
  let muito = 0
  const gabarito = [0, 0, 0, 0, 0]
  const dificuldade = {}
  const poucas = []
  const piores = []
  for (const q of questoes) {
    dificuldade[q.dificuldade] = (dificuldade[q.dificuldade] ?? 0) + 1
    if (!Array.isArray(q.alternativas) || q.alternativas.length !== 5) {
      poucas.push(q)
      continue
    }
    gabarito[q.correta] += 1
    const tamanhos = q.alternativas.map((a) => a.length)
    const certa = tamanhos[q.correta]
    const maiorDistrator = Math.max(...tamanhos.filter((_, i) => i !== q.correta))
    if (certa > maiorDistrator) mais += 1
    if (certa >= 1.5 * maiorDistrator) {
      muito += 1
      piores.push({ q, razao: certa / maiorDistrator })
    }
  }
  const n = questoes.length - poucas.length
  const pct = n ? (100 * mais) / n : 0
  console.log(`\n== ${arquivo}`)
  console.log(`questões: ${questoes.length} (com 5 alternativas: ${n})`)
  console.log(`correta é a mais longa: ${mais} (${pct.toFixed(1)}%; ao acaso ≈ 20%)`)
  console.log(`correta ≥ 1,5x o maior distrator: ${muito}`)
  console.log(`gabarito A-E: ${gabarito.join(' / ')}`)
  console.log(`dificuldade declarada: ${JSON.stringify(dificuldade)}`)
  if (poucas.length) console.log(`com número de alternativas ≠ 5: ${poucas.length}`)
  piores.sort((a, b) => b.razao - a.razao)
  for (const { q, razao } of piores.slice(0, 10)) {
    console.log(`  [${razao.toFixed(1)}x] ${q.materia} / ${q.assunto}: ${q.enunciado.slice(0, 90)}…`)
  }
  if (process.argv.length > 2 && pct > 25) {
    falhou = true
    console.log('  ✗ lote reprovado: a alternativa correta é a mais longa em mais de 25% das questões.')
  }
}
process.exit(falhou ? 1 : 0)
