// Acrescenta "ano" e "maisCobrada" ao seed-jurisprudencia.json (criterio em
// jurisprudencia-cobrada.mjs). Idempotente.   node tools/curar-jurisprudencia.mjs
import { readFileSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { curar } from './jurisprudencia-cobrada.mjs'

const arquivo = join(dirname(fileURLToPath(import.meta.url)), '..', 'backend/src/main/resources/seed-jurisprudencia.json')
const seed = JSON.parse(readFileSync(arquivo, 'utf8')).map(curar)
writeFileSync(arquivo, `${JSON.stringify(seed, null, 2)}\n`, 'utf8')
const sel = seed.filter((r) => r.maisCobrada)
console.log(`${sel.length} de ${seed.length} marcadas como mais cobradas (vigentes); sem ano: ${sel.filter((r) => !r.ano).length}`)
