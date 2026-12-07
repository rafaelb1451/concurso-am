// Separa palavras que a extração do PDF colou ("Assinaleaopçãoemquearelação" -> "Assinale a opção
// em que a relação"). Só atua nas questões de PROVA do seed-extra.
//
//   node tools/corrigir-colagem.mjs relatorio   mostra exemplos sem gravar
//   node tools/corrigir-colagem.mjs gravar      grava no seed-extra
//
// Vocabulário: as palavras dos próprios seeds (milhões de caracteres de português jurídico e
// de prova), com frequência. Um trecho colado é segmentado por programação dinâmica, minimizando
// o custo -log(frequência); a correção só é aplicada se TODOS os pedaços forem palavras
// conhecidas — na dúvida, o texto fica como está.
import { readFileSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { createHash } from 'node:crypto'

/** Mesma normalização de QuestionPayload.hashDe (Java) e de tools/revisoes.mjs. */
const hashDe = (t) => createHash('sha256').update(t.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase()
  .replace(/[^a-z0-9 ]/g, ' ').replace(/\s+/g, ' ').trim(), 'utf8').digest().subarray(0, 16).toString('hex')

const raiz = join(dirname(fileURLToPath(import.meta.url)), '..')
const res = join(raiz, 'backend/src/main/resources')
const arqExtra = join(res, 'seed-extra.json')
const extra = JSON.parse(readFileSync(arqExtra, 'utf8'))
const completo = JSON.parse(readFileSync(join(res, 'seed-completo.json'), 'utf8'))

const LETRA = /[A-Za-zÀ-ÖØ-öø-ÿ]+/g
const MIN_COLADO = 16

// vocabulário a partir dos textos (palavras curtas o bastante para não serem coladas)
const freq = new Map()
for (const q of [...completo, ...extra]) {
  for (const t of [q.enunciado, ...(q.alternativas ?? []), q.explicacao ?? '']) {
    for (const w of (t ?? '').match(LETRA) ?? []) {
      const k = w.toLowerCase()
      freq.set(k, (freq.get(k) ?? 0) + 1)
    }
  }
}
// palavras de uma letra só valem se forem as do português
for (const k of [...freq.keys()]) if (k.length === 1 && !'aeoéàô'.includes(k)) freq.delete(k)
const CURTAS = new Set(('a o e é à as os ao aos da do das dos de em no na nos nas um uma se que por com sem sua seu não foi há já ser são era tem mas nem ou até lei art nº sob qual pelo pela fim ano dia uso via bem mal vez dez seis sete oito nove três dois duas cem mil').split(' '))
const total = [...freq.values()].reduce((a, b) => a + b, 0)
const custo = (w) => {
  const f = freq.get(w)
  // palavra desconhecida: só se for longa, e cara (permite "reafirmou" dentro de um bloco colado)
  if (!f || f < 2) return w.length >= 6 ? 32 + w.length : Infinity
  // pedaço curto só se for palavra gramatical comum (evita "su per in tendência")
  if (w.length <= 3 && !CURTAS.has(w)) return Infinity
  // 'tributários e' é mais provável que 'tributário se' dentro de um bloco colado
  return -Math.log(f / total) + (w === 'se' ? 3 : 0)
}

function segmentar(palavra) {
  const s = palavra.toLowerCase()
  const n = s.length
  const melhor = new Array(n + 1).fill(Infinity)
  const corte = new Array(n + 1).fill(-1)
  melhor[0] = 0
  for (let i = 1; i <= n; i++) {
    for (let j = Math.max(0, i - 22); j < i; j++) {
      const c = melhor[j] + custo(s.slice(j, i))
      if (c < melhor[i]) { melhor[i] = c; corte[i] = j }
    }
  }
  if (melhor[n] === Infinity) return null
  const partes = []
  for (let i = n; i > 0; i = corte[i]) partes.unshift(palavra.slice(corte[i], i))
  return partes.length > 1 ? partes.join(' ') : null
}

const PREFIXOS = /^(anti|in|des|sub|super|inter|pr[ée]|re|auto|micro|macro|extra|semi|multi|p[óo]s|pr[óo]|co|ex|infra|ultra|contra|sobre)$/i

function partir(w, minimo) {
  if (w.length < minimo || (freq.get(w.toLowerCase()) ?? 0) >= 2) return w
  if (/^[A-ZÀ-Ö]+$/.test(w)) return w
  const p = segmentar(w)
  // "antijuridicidade" não é "anti juridicidade": prefixo solto no começo invalida a separação
  // nem advérbio em -mente ("argumentativa mente") nem sufixo de derivação solto no fim
  // ("intermunicipal idade", "transnacional ização", "transversal idade")
  if (!p || PREFIXOS.test(p.split(' ')[0]) || /^(mente|idade|idades|iza[çc][ãa]o|iza[çc][õo]es|izad[oa]s?|ismo|ista)$/i.test(p.split(' ').at(-1))) return w
  return p
}

function corrigir(texto) {
  if (!texto) return texto
  // 1ª passada: só trechos longos (sinal forte de colagem)
  const t1 = texto.replace(LETRA, (w) => partir(w, MIN_COLADO))
  if (t1 === texto) return texto
  // texto comprovadamente colado: 2ª passada mais fina e espaço depois da pontuação
  let t = t1.replace(LETRA, (w) => partir(w, 10))
  if (!/[<>=]|https?:/.test(t)) {
    t = t.replace(/([a-zà-ÿ0-9)])([,;:])([A-Za-zÀ-ÿ])/g, '$1$2 $3')
    t = t.replace(/([a-zà-ÿ]{2})\.([A-ZÀ-Ö][a-zà-ÿ])/g, '$1. $2')
  }
  return t
}

const hashesCompleto = new Set(completo.map((q) => hashDe(q.enunciado)))
let questoes = 0
let trechos = 0
const exemplos = []
for (const q of extra) {
  if (q.origem !== 'PROVA') continue
  // só questão ainda não importada (sem assunto): mudar o enunciado de uma que já está no banco
  // muda o hash e a faria entrar de novo como questão nova
  if ((q.assunto ?? '').trim()) continue
  // mudar o enunciado muda o hash: duplicata do seed-completo viraria questão nova
  if (hashesCompleto.has(hashDe(q.enunciado))) continue
  let mudou = false
  const novoEnunciado = corrigir(q.enunciado)
  if (novoEnunciado !== q.enunciado) {
    exemplos.push([q.enunciado, novoEnunciado]); mudou = true; trechos++
    if (process.argv[2] === 'gravar') q.enunciado = novoEnunciado
  }
  const novas = q.alternativas.map(corrigir)
  novas.forEach((a, i) => { if (a !== q.alternativas[i]) { mudou = true; trechos++ } })
  if (process.argv[2] === 'gravar') q.alternativas = novas
  if (mudou) questoes++
}
console.log(`vocabulário: ${freq.size} palavras · questões corrigidas: ${questoes} · textos alterados: ${trechos}`)
for (const [a, b] of exemplos.slice(0, Number(process.argv[3] ?? 6))) {
  const i = [...a].findIndex((c, k) => c !== b[k])
  console.log(`\n- ${a.slice(Math.max(0, i - 30), i + 110)}\n+ ${b.slice(Math.max(0, i - 30), i + 120)}`)
}
if (process.argv[2] === 'gravar') {
  writeFileSync(arqExtra, JSON.stringify(extra, null, 2))
  console.log('gravado em', arqExtra)
}
