// Corrige matéria/assunto de questões já existentes (classificação automática errada).
//
//   node tools/reclassificar.mjs            mostra o que mudaria
//   node tools/reclassificar.mjs gravar     grava no seed-extra (hash e ordem intactos)
//
// A lista fica em backend/revisoes/reclassificar.json: [{ de, ate, materia, assunto? }]
// (ids e<índice>). O `montar` do revisoes.mjs leva a mesma lista ao seed-revisoes.json, que o
// RevisaoLoader aplica em todo boot — é assim que a correção chega ao banco de produção.
import { readFileSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const raiz = join(dirname(fileURLToPath(import.meta.url)), '..')
const arqExtra = join(raiz, 'backend/src/main/resources/seed-extra.json')

/** Expande a lista em [{ i, materia, assunto }] sobre o seed-extra informado. */
export function reclassificacoes(extra) {
  const lista = JSON.parse(readFileSync(join(raiz, 'backend/revisoes/reclassificar.json'), 'utf8'))
  const saida = []
  for (const r of lista) {
    if (!/^e\d+$/.test(r.de) || !/^e\d+$/.test(r.ate)) throw new Error(`id inválido: ${r.de}–${r.ate}`)
    for (let i = Number(r.de.slice(1)); i <= Number(r.ate.slice(1)); i++) {
      const q = extra[i]
      if (!q) throw new Error(`e${i} não existe`)
      const assunto = r.manterAssuntoDaMateria && q.materia === r.materia ? q.assunto : (r.assunto ?? q.assunto)
      saida.push({ i, materia: r.materia, assunto })
    }
  }
  return saida
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const extra = JSON.parse(readFileSync(arqExtra, 'utf8'))
  let mudou = 0
  for (const r of reclassificacoes(extra)) {
    const q = extra[r.i]
    if (q.materia === r.materia && q.assunto === r.assunto) continue
    console.log(`e${r.i}: ${q.materia} / ${q.assunto}  →  ${r.materia} / ${r.assunto}`)
    q.materia = r.materia
    q.assunto = r.assunto
    mudou++
  }
  console.log(`${mudou} questões reclassificadas`)
  if (process.argv[2] === 'gravar' && mudou) writeFileSync(arqExtra, JSON.stringify(extra, null, 2))
}
