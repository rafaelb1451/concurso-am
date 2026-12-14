// Converte um lote autoral escrito em texto (backend/lotes/fontes/*.txt) em JSON de lote.
//   node tools/extrair/texto-para-lote.mjs fonte.txt saida.json --materia "Legislação do SUS" \
//        --banca FGV --concursos SESAU-RO,SUSAM-AM [--verificado 2026-12-01]
// Bloco: "assunto:", "fundamento:", "dificuldade:", "enunciado:", alternativas "A) ..." com a
// correta marcada "C*) ...", "explicacao:". Blocos separados por "---"; "#" é comentário.
import { readFileSync, writeFileSync } from 'node:fs'

const [fonte, saida, ...resto] = process.argv.slice(2)
const opt = {}
for (let i = 0; i < resto.length; i += 2) opt[resto[i].replace(/^--/, '')] = resto[i + 1]
if (!fonte || !saida || !opt.materia || !opt.banca || !opt.concursos) {
  console.error('uso: texto-para-lote.mjs fonte.txt saida.json --materia M --banca B --concursos A,B')
  process.exit(1)
}
const blocos = readFileSync(fonte, 'utf8').split(/^---\s*$/m)
  .map((b) => b.split('\n').filter((l) => !l.startsWith('#')).join('\n').trim()).filter(Boolean)
const erros = []
const lote = blocos.map((b, n) => {
  const campo = (k) => (b.match(new RegExp(`^${k}:\\s*(.+)$`, 'm')) || [])[1]?.trim()
  // Item de julgamento (Cebraspe): "gabarito: Certo" ou "gabarito: Errado", sem alternativas.
  const ce = campo('gabarito')
  const alts = ce
    ? [['', 'A', ce === 'Certo' ? '*' : undefined, 'Certo'], ['', 'B', ce === 'Errado' ? '*' : undefined, 'Errado']]
    : [...b.matchAll(/^([A-E])(\*)?\)\s*(.+)$/gm)]
  const correta = alts.findIndex((a) => a[2])
  const q = {
    materia: opt.materia, assunto: campo('assunto'), origem: 'AUTORAL', banca: opt.banca,
    fundamento: campo('fundamento'), dificuldade: Number(campo('dificuldade') ?? 2),
    enunciado: campo('enunciado'), alternativas: alts.map((a) => a[3].trim()), correta,
    explicacao: campo('explicacao'), concursos: opt.concursos.split(','),
    verificadoEm: opt.verificado || new Date().toISOString().slice(0, 10),
  }
  const ok = q.assunto && q.fundamento && q.enunciado && q.enunciado.length >= 15 && q.explicacao && (alts.length === 5 || (ce && ['Certo', 'Errado'].includes(ce)))
    && correta >= 0 && alts.filter((a) => a[2]).length === 1 && [1, 2, 3].includes(q.dificuldade)
  if (!ok) erros.push(`bloco ${n + 1}: ${(q.enunciado || b).slice(0, 60)}`)
  return q
})
if (erros.length) { console.error(erros.join('\n')); process.exit(1) }
writeFileSync(saida, JSON.stringify(lote, null, 2) + '\n')
const dist = (lote[0]?.alternativas.length === 2 ? 'CE' : 'ABCDE').split('').map((l, i) => `${l}:${lote.filter((q) => q.correta === i).length}`).join(' ')
console.log(`${lote.length} questões -> ${saida} (gabarito ${dist})`)
