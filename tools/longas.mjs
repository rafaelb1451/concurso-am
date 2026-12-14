// Lista as questões em que a correta é estritamente a mais longa (mostra a margem), para ajustar o texto.
import { readFileSync } from 'node:fs'
const l = JSON.parse(readFileSync(process.argv[2], 'utf8'))
let n = 0
l.forEach((q, i) => {
  const L = q.alternativas.map((a) => a.length), m = Math.max(...L.filter((_, k) => k !== q.correta))
  if (L[q.correta] > m) { n++; console.log(`${i + 1} (+${L[q.correta] - m}) ${q.alternativas[q.correta]} || maior: ${q.alternativas.find((a, k) => k !== q.correta && a.length === m)}`) }
})
console.log(n, 'de', l.length)
