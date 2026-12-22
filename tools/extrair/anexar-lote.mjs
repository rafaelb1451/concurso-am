// Anexa lotes gerados por fgv-caderno.py ao seed-extra, sem duplicar (hash do enunciado,
// contra o seed-completo e o próprio seed-extra). Nunca reordena: as revisões usam o índice.
//   node tools/extrair/anexar-lote.mjs lote1.json [lote2.json ...]
import { readFileSync, writeFileSync } from 'node:fs'
import { createHash } from 'node:crypto'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const res = join(dirname(fileURLToPath(import.meta.url)), '../../backend/src/main/resources')
const arq = join(res, 'seed-extra.json')
const hashDe = (t) => createHash('sha256').update(t.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase()
  .replace(/[^a-z0-9 ]/g, ' ').replace(/\s+/g, ' ').trim(), 'utf8').digest().subarray(0, 16).toString('hex')
const extra = JSON.parse(readFileSync(arq, 'utf8'))
const completo = JSON.parse(readFileSync(join(res, 'seed-completo.json'), 'utf8'))
const ja = new Set([...completo, ...extra].map((q) => hashDe(q.enunciado)))
for (const lote of process.argv.slice(2)) {
  let novas = 0, dup = 0
  for (const q of JSON.parse(readFileSync(lote, 'utf8'))) {
    const h = hashDe(q.enunciado)
    if (ja.has(h)) { dup++; continue }
    // Lista vazia vira PM-AM e PC-AM no importador: Física e Direito Agrário já contaram como PM-AM assim.
    if (!q.concursos?.length) q.concursos = ['BANCO-GERAL']
    ja.add(h); extra.push(q); novas++
  }
  console.log(`${lote.split('/').pop()}: +${novas} (duplicadas: ${dup})`)
}
writeFileSync(arq, JSON.stringify(extra, null, 2))
console.log('seed-extra:', extra.length)
