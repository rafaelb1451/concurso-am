// Confere o gabarito das questões de prova já no seed-extra contra uma extração nova e validada
// (tools/extrair/fgv-caderno.py, que confere o número impresso de cada questão).
//
//   node tools/extrair/conferir-gabarito.mjs <lote-novo.json> "<trecho do fundamento>" [--gravar]
//
// Casa cada questão do banco com a do caderno pelo enunciado + alternativas (similaridade de
// palavras) e compara o TEXTO da alternativa correta — assim funciona mesmo se o tipo do caderno
// usado antes era outro. Com --gravar, corrige o índice `correta` no seed-extra quando o texto
// oficial está entre as alternativas da questão. Só mexe no seed-extra (seed-completo está em
// produção e o RevisaoLoader não aceita trocar gabarito).
import { readFileSync, writeFileSync, readdirSync, existsSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { createHash } from 'node:crypto'
const hashDe = (t) => createHash('sha256').update(t.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase()
  .replace(/[^a-z0-9 ]/g, ' ').replace(/\s+/g, ' ').trim(), 'utf8').digest().subarray(0, 16).toString('hex')

const res = join(dirname(fileURLToPath(import.meta.url)), '../../backend/src/main/resources')
const [, , arqNovo, filtro, flag] = process.argv
const gravar = flag === '--gravar'
// usa a versão completa do caderno (com anuladas), gerada ao lado do lote
const arqTodas = arqNovo.replace(/\.json$/, '.todas.json')
const novo = JSON.parse(readFileSync(arqTodas, 'utf8'))
const extra = JSON.parse(readFileSync(join(res, 'seed-extra.json'), 'utf8'))
const completo = JSON.parse(readFileSync(join(res, 'seed-completo.json'), 'utf8'))

const palavras = (t) => new Set(t.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase()
  .replace(/[^a-z0-9 ]/g, ' ').split(/\s+/).filter((w) => w.length > 2))
const bruto = (t) => t.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase().replace(/[^a-z0-9]/g, '')
const jac = (a, b) => {
  let i = 0
  for (const x of a) if (b.has(x)) i++
  return i / Math.max(1, a.size + b.size - i)
}
// casa pelo ENUNCIADO (alternativas como "I, apenas / I e II, apenas" se repetem entre questões)
const assinatura = (q) => palavras(q.enunciado)
const assinaturaAlt = (q) => palavras(q.alternativas.join(' '))
const novosSig = novo.map((n) => ({ n, s: assinatura(n), a: assinaturaAlt(n) }))

let enunciados = 0, textos = 0, iguais = 0, corrigidas = 0, semPar = 0, semAlternativa = 0, anuladas = 0
const remover = new Set()
const trocas = []
const checar = (q, onde) => {
  const s = assinatura(q)
  let melhor = null, nota = 0
  const sa = assinaturaAlt(q)
  // contenção: o enunciado do banco (às vezes sem o texto-base) tem de estar dentro do novo;
  // entre os candidatos, desempata pela semelhança das alternativas
  for (const x of novosSig) {
    let inter = 0
    for (const w of s) if (x.s.has(w) || x.a.has(w)) inter++
    const cont = inter / Math.max(1, s.size)
    const j = cont + 0.5 * jac(sa, x.a)
    if (cont >= 0.8 && j > nota) { nota = j; melhor = x.n }
  }
  if (!melhor) { semPar++; console.log(`SEM PAR (${nota.toFixed(2)}): ${q.enunciado.slice(0, 100)}`); return }
  if (melhor.status === 'anulada') {
    anuladas++
    console.log(`ANULADA (sai do banco) [${onde}]: ${q.enunciado.slice(0, 100)}`)
    if (gravar && onde === 'extra') remover.add(q)
    return
  }
  const oficial = palavras(melhor.alternativas[melhor.correta])
  // alternativas curtas ("V – V – F", "I e II, apenas", "R$ 30"): compara o texto inteiro
  const notas = q.alternativas.map((a) => oficial.size < 3
    ? (bruto(a) === bruto(melhor.alternativas[melhor.correta]) ? 1 : 0)
    : jac(palavras(a), oficial))
  const idx = notas.indexOf(Math.max(...notas))
  // alternativas na mesma ordem e parecidas: adota o texto da extração nova (sem o lixo de
  // rodapé/cabeçalho que a extração antiga grudava, ex. "Prompt de Comando. Conhecimentos Específicos")
  const mesmas = melhor.alternativas.length === q.alternativas.length && q.alternativas.every((a, i) =>
    bruto(a) === bruto(melhor.alternativas[i]) || jac(palavras(a), palavras(melhor.alternativas[i])) >= 0.5
    || bruto(a).startsWith(bruto(melhor.alternativas[i])))
  if (mesmas && melhor.alternativas.every((a) => a.trim())) {
    const novas = melhor.alternativas.map((a) => a.trim())
    if (novas.some((a, i) => a !== q.alternativas[i])) {
      textos++
      if (gravar && onde === 'extra') q.alternativas = novas
    }
  }
  // enunciado truncado pela extração antiga (começo perdido: "para seu irmão Gilson e as 48..."):
  // adota o da extração nova; o hash muda, então registra o par antigo→novo para os comentários
  // só quando o enunciado do banco começa no meio de uma frase (minúscula): o resto é ruído de cabeçalho
  if (melhor.enun && /^[a-zà-ú]/.test(q.enunciado.trim()) && !bruto(q.enunciado).includes(bruto(melhor.enun).slice(0, 50))) {
    const usarTexto = melhor.texto_base && /\btexto\b|“/.test(melhor.enun)
    const novo = (usarTexto ? melhor.texto_base + '\n\n' : '') + melhor.enun.trim()
    enunciados++
    console.log(`ENUNCIADO REFEITO [${onde}]: ${q.enunciado.slice(0, 70)} → ${melhor.enun.slice(0, 70)}`)
    if (gravar && onde === 'extra') { trocas.push([hashDe(q.enunciado), hashDe(novo)]); q.enunciado = novo }
  }
  const idxFinal = mesmas ? melhor.correta : idx
  if (idxFinal === q.correta) { iguais++; return }
  if (mesmas) {
    corrigidas++
    console.log(`CORRIGE ${'ABCDE'[q.correta]}→${'ABCDE'[idxFinal]} [${onde}]: ${q.enunciado.slice(0, 90)}`)
    if (gravar && onde === 'extra') q.correta = idxFinal
    return
  }
  if (notas[idx] < 0.6) { semAlternativa++; console.log(`SEM ALTERNATIVA: ${q.enunciado.slice(0, 100)}`); return }
  corrigidas++
  console.log(`CORRIGE ${'ABCDE'[q.correta]}→${'ABCDE'[idx]} [${onde}]: ${q.enunciado.slice(0, 90)}\n   oficial: ${q.alternativas[idx].slice(0, 90)}`)
  if (gravar && onde === 'extra') q.correta = idx
}
for (const q of completo) if (q.origem === 'PROVA' && (q.fundamento ?? '').includes(filtro)) checar(q, 'completo')
for (const q of extra) if (q.origem === 'PROVA' && (q.fundamento ?? '').includes(filtro)) checar(q, 'extra')
console.log(`${filtro}: iguais ${iguais} · gabarito corrigido ${corrigidas} · anuladas ${anuladas} · alternativas limpas ${textos} · enunciados refeitos ${enunciados} · sem par ${semPar} · sem alternativa ${semAlternativa}`)
if (gravar) {
  // só remove dentro do bloco de provas (nenhuma revisão aponta para essas posições)
  writeFileSync(join(res, 'seed-extra.json'), JSON.stringify(extra.filter((q) => !remover.has(q)), null, 2))
  // comentários já escritos seguem a questão quando o enunciado (e o hash) muda
  const dirC = join(res, '../../../comentarios')
  if (trocas.length && existsSync(dirC)) {
    const mapa = new Map(trocas)
    for (const nome of readdirSync(dirC).filter((n) => n.endsWith('.json'))) {
      const itens = JSON.parse(readFileSync(join(dirC, nome), 'utf8'))
      let mudou = false
      for (const it of itens) if (mapa.has(it.h)) { it.h = mapa.get(it.h); mudou = true }
      if (mudou) writeFileSync(join(dirC, nome), JSON.stringify(itens, null, 1) + '\n')
    }
  }
}
