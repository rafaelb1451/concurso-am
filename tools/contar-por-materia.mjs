// Conta as questões ATIVAS por matéria, como o app as serve: seeds sem duplicata de hash,
// com a matéria corrigida e as desativadas das revisões aplicadas.
// uso: node tools/contar-por-materia.mjs [minimo=500]
import { readFileSync } from 'node:fs'
import { createHash } from 'node:crypto'
const res = 'backend/src/main/resources/'
const ler = (n) => JSON.parse(readFileSync(res + n, 'utf8'))
const hashDe = (e) => createHash('sha256').update(e.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase()
  .replace(/[^a-z0-9 ]/g, ' ').replace(/\s+/g, ' ').trim(), 'utf8').digest().subarray(0, 16).toString('hex')
const rev = new Map(ler('seed-revisoes.json').map((r) => [r.hash, r]))
const vistos = new Set()
const por = new Map()
for (const q of [...ler('seed-completo.json'), ...ler('seed-extra.json')]) {
  const h = hashDe(q.enunciado)
  if (vistos.has(h)) continue
  vistos.add(h)
  const r = rev.get(h)
  if (r && r.ativa === false) continue
  const m = r?.materia ?? q.materia
  por.set(m, (por.get(m) ?? 0) + 1)
}
const minimo = Number(process.argv[2] ?? 500)
const lista = [...por].sort((a, b) => a[1] - b[1])
for (const [m, n] of lista) console.log(String(n).padStart(5), m, n < minimo ? `(faltam ${minimo - n})` : '')
console.log('total', lista.reduce((s, [, n]) => s + n, 0), '| abaixo de', minimo + ':', lista.filter(([, n]) => n < minimo).length)
