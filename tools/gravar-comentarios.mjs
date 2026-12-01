// Converte um rascunho de comentários em backend/comentarios/<nome>.json, prefixando o gabarito.
//   node tools/gravar-comentarios.mjs rascunho.txt nome-do-arquivo
// Rascunho: um comentário por linha, "<início do hash, 8+ hex> <texto do comentário>".
// O gabarito vem do banco: "Gabarito: C." ou, em questão Certo/Errado, "Gabarito: Errado.".
import { readFileSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import { questoesDoBanco, dirComentarios } from './comentarios.mjs'

const [arquivo, nome] = process.argv.slice(2)
const banco = [...questoesDoBanco().entries()]
const saida = []
for (const linha of readFileSync(arquivo, 'utf8').split('\n')) {
  const m = /^([0-9a-f]{8,32})\s+(.+)$/.exec(linha.trim())
  if (!m) continue
  const achados = banco.filter(([h]) => h.startsWith(m[1]))
  if (achados.length !== 1) { console.error(`✗ ${m[1]}: ${achados.length} questões`); process.exitCode = 1; continue }
  const [h, q] = achados[0]
  const ce = q.alternativas.length === 2 && q.alternativas[0] === 'Certo'
  const gab = ce ? q.alternativas[q.correta] : 'ABCDE'[q.correta]
  saida.push({ h, c: q.correta, e: `Gabarito: ${gab}. ${m[2].trim()}` })
}
writeFileSync(join(dirComentarios, `${nome}.json`), JSON.stringify(saida, null, 1) + '\n')
console.log(`${saida.length} comentários em ${nome}.json`)
