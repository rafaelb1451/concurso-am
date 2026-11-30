// Tira do seed-extra questões de prova inaproveitáveis (dependem de figura que não veio, enunciado
// perdido na extração). Só no bloco de provas, que nenhuma revisão referencia por índice.
//   node tools/remover-questao.mjs <prefixo-do-hash> [...]
import { readFileSync, writeFileSync } from 'node:fs'
import { join, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
import { hashDe } from './comentarios.mjs'
const arq = join(dirname(fileURLToPath(import.meta.url)), '../backend/src/main/resources/seed-extra.json')
const e = JSON.parse(readFileSync(arq, 'utf8'))
const alvos = process.argv.slice(2)
const r = e.filter((q, i) => !(i >= 1254 && q.origem === 'PROVA' && alvos.some((a) => hashDe(q.enunciado).startsWith(a))))
writeFileSync(arq, JSON.stringify(r, null, 2))
console.log(`removidas: ${e.length - r.length}`)
