// Redistribui a posição da alternativa correta de um lote autoral (JSON) para que o gabarito
// fique equilibrado (A–E), sem mudar o texto. Uso: node tools/balancear-lote.mjs lote.json [semente]
// Só reordena alternativas de lotes NOVOS, antes de anexar ao seed-extra (nunca em questão já publicada).
import { readFileSync, writeFileSync } from 'node:fs'
const [arq, semente = '1'] = process.argv.slice(2)
const lote = JSON.parse(readFileSync(arq, 'utf8'))
let s = Number(semente) || 1
const rnd = () => (s = (s * 1664525 + 1013904223) % 4294967296) / 4294967296
// sequência equilibrada: blocos de 5 posições embaralhadas
const alvo = []
while (alvo.length < lote.length) {
  const b = [0, 1, 2, 3, 4]
  for (let i = 4; i > 0; i--) { const j = Math.floor(rnd() * (i + 1)); [b[i], b[j]] = [b[j], b[i]] }
  alvo.push(...b)
}
lote.forEach((q, n) => {
  if (q.alternativas.length !== 5) return
  const certa = q.alternativas[q.correta]
  const outras = q.alternativas.filter((_, i) => i !== q.correta)
  outras.splice(alvo[n], 0, certa)
  q.alternativas = outras
  q.correta = alvo[n]
})
writeFileSync(arq, JSON.stringify(lote, null, 2) + '\n')
const d = [0, 1, 2, 3, 4].map((i) => `${'ABCDE'[i]}:${lote.filter((q) => q.correta === i).length}`).join(' ')
console.log(`${lote.length} questões, gabarito ${d}`)
