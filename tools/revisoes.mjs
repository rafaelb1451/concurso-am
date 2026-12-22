// Revisão de alternativas de questões já existentes (ver RevisaoLoader no backend).
//
//   node tools/revisoes.mjs listar [quantidade] [pular]   piores "correta mais longa" ainda não revisadas
//   node tools/revisoes.mjs montar                         valida backend/revisoes/*.json e gera
//                                                          backend/src/main/resources/seed-revisoes.json
//
// Arquivo de trabalho (backend/revisoes/rev-NN.json): array de
//   { "id": "c123", "alt": { "2": "novo texto da alternativa C", "4": "..." } }
// Para corrigir só o "fundamento", use backend/revisoes/fundamentos.json ({ "id": "texto" }).
// "id" = c<índice no seed-completo> ou e<índice no seed-extra>; "alt" traz SÓ as alternativas
// alteradas (índice 0–4). O gabarito nunca muda: o loader recusa revisão que mexa na ordem.
import { readFileSync, readdirSync, writeFileSync, existsSync } from 'node:fs'
import { createHash } from 'node:crypto'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const raiz = join(dirname(fileURLToPath(import.meta.url)), '..')
const res = join(raiz, 'backend/src/main/resources')
const dirRev = join(raiz, 'backend/revisoes')
const seeds = {
  c: JSON.parse(readFileSync(join(res, 'seed-completo.json'), 'utf8')),
  e: JSON.parse(readFileSync(join(res, 'seed-extra.json'), 'utf8')),
}

/** Mesma normalização de QuestionPayload.hashDe (Java). */
export function hashDe(enunciado) {
  const t = enunciado
    .normalize('NFD')
    .replace(/\p{M}/gu, '')
    .toLowerCase()
    .replace(/[^a-z0-9 ]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
  return createHash('sha256').update(t, 'utf8').digest().subarray(0, 16).toString('hex')
}

function questao(id) {
  const q = seeds[id[0]]?.[Number(id.slice(1))]
  if (!q) throw new Error(`id inexistente: ${id}`)
  return q
}

function razao(alts, correta) {
  const t = alts.map((a) => a.length)
  return t[correta] / Math.max(...t.filter((_, i) => i !== correta))
}

/** ids tirados de circulação (backend/revisoes/desativar.json). */
function desativados() {
  const f = join(dirRev, 'desativar.json')
  return existsSync(f) ? new Set(JSON.parse(readFileSync(f, 'utf8')).ids) : new Set()
}

/** hashes de questões que não estão mais nos seeds (removidas deles depois de importadas). */
function desativadosPorHash() {
  const f = join(dirRev, 'desativar.json')
  return existsSync(f) ? JSON.parse(readFileSync(f, 'utf8')).hashes ?? [] : []
}

function carregarTrabalho() {
  const mapa = new Map()
  if (!existsSync(dirRev)) return mapa
  for (const nome of readdirSync(dirRev).filter((n) => /^rev-.*.json$/.test(n)).sort()) {
    for (const item of JSON.parse(readFileSync(join(dirRev, nome), 'utf8'))) {
      mapa.set(item.id, { ...item, arquivo: nome })
    }
  }
  return mapa
}

const [, , comando, a1, a2] = process.argv

if (comando === 'listar') {
  const qtd = Number(a1 ?? 30)
  const pular = Number(a2 ?? 0)
  const feitos = carregarTrabalho()
  const fora = desativados()
  const candidatos = []
  const so = process.argv[5]
  for (const [k, lista] of Object.entries(seeds)) {
    if (so && k !== so) continue
    lista.forEach((q, i) => {
      const id = `${k}${i}`
      if (q.origem !== 'AUTORAL' || q.alternativas?.length !== 5 || feitos.get(id)?.alt || fora.has(id)) return
      const r = razao(q.alternativas, q.correta)
      if (r > 1) candidatos.push({ id, q, r })
    })
  }
  candidatos.sort((x, y) => y.r - x.r)
  console.log(`pendentes com correta mais longa: ${candidatos.length}`)
  for (const { id, q, r } of candidatos.slice(pular, pular + qtd)) {
    console.log(`\n${id} [${r.toFixed(2)}x] ${q.materia} / ${q.assunto} — correta ${'ABCDE'[q.correta]}`)
    console.log(`Q: ${q.enunciado.replace(/\s+/g, ' ').slice(0, 260)}`)
    q.alternativas.forEach((a, i) => console.log(`${i}${i === q.correta ? '*' : ' '} ${a}`))
  }
} else if (comando === 'montar') {
  const saida = []
  let erros = 0
  let aindaMaisLonga = 0
  for (const [id, item] of carregarTrabalho()) {
    const q = questao(id)
    const alts = [...q.alternativas]
    for (const [k, texto] of Object.entries(item.alt ?? {})) {
      const i = Number(k)
      if (!(i >= 0 && i < alts.length) || !texto?.trim()) {
        console.log(`✗ ${item.arquivo} ${id}: alternativa ${k} inválida`)
        erros++
        continue
      }
      alts[i] = texto.trim()
    }
    if (new Set(alts).size !== alts.length) {
      console.log(`✗ ${item.arquivo} ${id}: alternativas repetidas`)
      erros++
    }
    const r = razao(alts, q.correta)
    // revisão só de explicação não mexe nas alternativas: a proporção delas não é erro desta revisão
    if (r > 1 && item.alt) aindaMaisLonga++
    if (r >= 1.25 && item.alt) {
      console.log(`✗ ${item.arquivo} ${id}: correta ainda ${r.toFixed(2)}x maior que o maior distrator`)
      erros++
    }
    const rev = { hash: hashDe(q.enunciado), alternativas: alts, correta: q.correta }
    if (item.explicacao) rev.explicacao = item.explicacao.trim()
    saida.push(rev)
  }
  const fora = desativados()
  for (const id of fora) {
    if (carregarTrabalho().has(id)) {
      console.log(`✗ ${id}: está em desativar.json e também foi revisada`)
      erros++
    }
    const h = hashDe(questao(id).enunciado)
    if (!saida.some((r) => r.hash === h)) saida.push({ hash: h, ativa: false })
  }
  // questões que já saíram dos seeds, mas continuam no banco de produção: só o hash resta
  for (const h of desativadosPorHash()) {
    if (!saida.some((r) => r.hash === h)) saida.push({ hash: h, ativa: false })
  }
  // comentários das provas oficiais (backend/comentarios/*.json), chave = hash
  const { questoesDoBanco, comentariosEscritos } = await import('./comentarios.mjs')
  const banco = questoesDoBanco()
  const hashesDesativados = new Set([...desativados()].map((id) => hashDe(questao(id).enunciado)))
  let comentarios = 0
  for (const [h, item] of comentariosEscritos()) {
    const q = banco.get(h)
    // questões Certo/Errado: "Gabarito: Certo." ou "Gabarito: Errado." (alternativas 0 e 1)
    const ce = /^Gabarito:\s*(Certo|Errado)\b/.exec(item.e ?? '')
    const letra = ce ? [ce[0], ce[1] === 'Certo' ? 'A' : 'B'] : /^Gabarito:\s*([A-E])\b/.exec(item.e ?? '')
    if (!q && hashesDesativados.has(h)) continue // comentário de questão tirada de circulação
    if (!q) { console.log(`✗ ${item.arquivo} ${h}: questão não está no banco`); erros++; continue }
    if (item.c !== q.correta) { console.log(`✗ ${item.arquivo} ${h}: c=${item.c}, banco=${q.correta}`); erros++; continue }
    if (!letra || 'ABCDE'.indexOf(letra[1]) !== q.correta) {
      console.log(`✗ ${item.arquivo} ${h}: o comentário deve começar com "Gabarito: ${'ABCDE'[q.correta]}."`); erros++; continue
    }
    if ((item.e ?? '').length < 120) { console.log(`✗ ${item.arquivo} ${h}: comentário curto demais`); erros++; continue }
    const existente = saida.find((r) => r.hash === h)
    if (existente) {
      if (existente.ativa === false) { console.log(`✗ ${item.arquivo} ${h}: questão desativada`); erros++; continue }
      existente.explicacao = item.e.trim()
    } else {
      saida.push({ hash: h, correta: q.correta, explicacao: item.e.trim() })
    }
    comentarios++
  }
  console.log(`comentários de prova: ${comentarios}`)
  // matéria/assunto corrigidos (backend/revisoes/reclassificar.json)
  const { reclassificacoes } = await import('./reclassificar.mjs')
  let reclass = 0
  for (const r of reclassificacoes(seeds.e)) {
    const h = hashDe(seeds.e[r.i].enunciado)
    const existente = saida.find((x) => x.hash === h)
    if (existente) Object.assign(existente, { materia: r.materia, assunto: r.assunto })
    else saida.push({ hash: h, materia: r.materia, assunto: r.assunto })
    reclass++
  }
  console.log(`reclassificadas: ${reclass}`)
  // nomes de matéria unificados (backend/revisoes/unificar-materias.json), depois da reclassificação
  const { unificar } = await import('./unificar-materias.mjs')
  const porHash = new Map(saida.map((x) => [x.hash, x]))
  let unificadas = 0
  for (const q of [...seeds.c, ...seeds.e]) {
    const h = hashDe(q.enunciado)
    const rev = porHash.get(h)
    const novo = unificar(rev?.materia ?? q.materia, rev?.assunto ?? q.assunto)
    if (!novo) continue
    if (rev) Object.assign(rev, novo)
    else {
      const nova = { hash: h, ...novo }
      saida.push(nova)
      porHash.set(h, nova)
    }
    unificadas++
  }
  console.log(`matérias unificadas: ${unificadas}`)
  // enunciados limpos (lixo de cabeçalho do caderno): backend/revisoes/enunciados.json
  const arqEnunciados = join(dirRev, 'enunciados.json')
  let limpos = 0
  if (existsSync(arqEnunciados)) {
    const forasDesativadas = desativados()
    const { textosBase } = await import('./limpar-enunciados.mjs')
    const comTextoBase = new Set(Object.keys(textosBase().questoes))
    for (const [id, texto] of Object.entries(JSON.parse(readFileSync(arqEnunciados, 'utf8')))) {
      if (forasDesativadas.has(id)) continue
      const h = hashDe(questao(id).enunciado)
      const existente = saida.find((x) => x.hash === h)
      if (existente) existente.enunciado = texto
      else saida.push({ hash: h, enunciado: texto })
      // questão que voltou porque o texto-base foi recuperado: reativa explicitamente (no banco
      // de produção ela está com ativa = false desde que entrou em desativar.json)
      if (comTextoBase.has(id)) (existente ?? saida[saida.length - 1]).ativa = true
      limpos++
    }
  }
  console.log(`enunciados limpos: ${limpos}`)
  // fundamento que cita a norma errada: backend/revisoes/fundamentos.json ({ "e123": "texto" }).
  // Fica fora dos rev-*.json: não mexe em alternativas e não passa pela trava do tamanho.
  const arqFundamentos = join(dirRev, 'fundamentos.json')
  let fundamentos = 0
  if (existsSync(arqFundamentos)) {
    const forasDeCirculacao = desativados()
    for (const [id, texto] of Object.entries(JSON.parse(readFileSync(arqFundamentos, 'utf8')))) {
      if (forasDeCirculacao.has(id)) continue
      if (!texto?.trim()) { console.log(`✗ fundamentos.json ${id}: vazio`); erros++; continue }
      const h = hashDe(questao(id).enunciado)
      const existente = saida.find((x) => x.hash === h)
      if (existente) existente.fundamento = texto.trim()
      else saida.push({ hash: h, fundamento: texto.trim() })
      fundamentos++
    }
  }
  console.log(`fundamentos corrigidos: ${fundamentos}`)
  writeFileSync(join(res, 'seed-revisoes.json'), JSON.stringify(saida, null, 1) + '\n')
  console.log(`revisões: ${saida.filter((r) => r.alternativas).length} · desativadas: ${saida.filter((r) => r.ativa === false).length} · ainda com a correta levemente mais longa: ${aindaMaisLonga} · erros: ${erros}`)
  process.exit(erros ? 1 : 0)
} else {
  console.log('uso: node tools/revisoes.mjs listar [qtd] [pular] | montar')
  process.exit(2)
}
