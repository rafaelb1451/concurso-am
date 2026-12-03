// Acha questões que dependem de material que não está no enunciado (texto-base, figura,
// tabela, charge). A extração do caderno pega só o enunciado de cada questão: o texto
// compartilhado ("Texto 1", "Leia o texto a seguir") e as imagens ficam de fora.
//
//   node tools/auditar-referencias.mjs            lista e resume
//   node tools/auditar-referencias.mjs --json     só os ids (para desativar.json)
//   node tools/auditar-referencias.mjs --conferir falha (CI) se surgir caso não conferido
import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const raiz = join(dirname(fileURLToPath(import.meta.url)), '..')
const res = join(raiz, 'backend/src/main/resources')
const fora = new Set(JSON.parse(readFileSync(join(raiz, 'backend/revisoes/desativar.json'), 'utf8')).ids)
const seeds = {
  c: JSON.parse(readFileSync(join(res, 'seed-completo.json'), 'utf8')),
  e: JSON.parse(readFileSync(join(res, 'seed-extra.json'), 'utf8')),
}

// "texto 1", "texto II", "texto X"
const TEXTO_NUMERADO = /\btextos?\s+(?:\d+|[IVX]{1,4})\b/i
// "do texto", "no texto", "o texto ..." referindo-se a um texto-base (não "texto do relatório")
const TEXTO_BASE = /\b(?:d?o|n[oa]|pelo|ao|segundo o|conforme o|de acordo com o|ao longo do|em todo o)\s+texto\b(?!\s+(?:do|da|de|legal|constitucional|normativo|da lei|digitado|selecionado|copiado|do relatório|do ofício))/i
const VISUAL = /\b(?:charge|tirinha|quadrinhos?|cartum|figura|imagem|gr[aá]fico|tabela|mapa|ilustra[cç][aã]o|infogr[aá]fico)\s+(?:abaixo|acima|a seguir|anterior|apresentad[ao]|mostrad[ao]|seguinte|representad[ao])\b|\b(?:observe|analise|considere)\s+(?:a|o)\s+(?:charge|tirinha|figura|imagem|gr[aá]fico|tabela|quadrinho)\b|\b(?:na|da|pela)\s+(?:charge|tirinha|figura|imagem)\b|\bsobre a (?:charge|tirinha|imagem|figura)\b/i
// trecho citado entre aspas longo o bastante para servir de texto-base
const CITACAO = /[“"«][^”"»]{160,}[”"»]/

// tabela anunciada e não reproduzida: "apresentava os seguintes balanços patrimoniais: Em 10/01..."
const TABELA_AUSENTE = /(?:seguintes?|abaixo|a seguir|do seguinte modo)[^.:]{0,90}:\s+(?:Em |Assinale|Com base|Além|Considerando|Sabendo|Nesse|Ao |A partir|Os contadores|Após|Diante|De acordo|Qual|Analise)|(?:seguintes?|seguinte) balanços? patrimonia(?:l|is),? em [\d/X]+\.\s/i

export function dependeDeMaterialAusente(q) {
  const en = q.enunciado || ''
  // o texto-base veio junto: "Texto 2 “...”" no início, ou citação longa
  if (/^\s*(?:FGV Conhecimento\s+)?Texto\s+(?:\d+|[IVX]+)\b/i.test(en) && en.length > 400) return null
  if (VISUAL.test(en)) return 'visual'
  if (TABELA_AUSENTE.test(en)) return 'tabela ausente'
  if (TEXTO_NUMERADO.test(en)) return 'texto numerado'
  if (TEXTO_BASE.test(en) && !CITACAO.test(en) && !/\b(leia|observe)\b[^.]{0,40}(texto|trecho|fragmento)\b[^:]*:\s*\S{3}/i.test(en)) {
    return 'texto-base'
  }
  return null
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  // questões que receberam o texto-base recuperado do caderno já estão completas
  const { textosBase } = await import('./limpar-enunciados.mjs')
  const comTexto = new Set(Object.keys(textosBase().questoes))
  const achados = []
  for (const [p, arr] of Object.entries(seeds)) {
    arr.forEach((q, i) => {
      const id = p + i
      if (fora.has(id) || comTexto.has(id)) return
      const motivo = dependeDeMaterialAusente(q)
      if (motivo) achados.push({ id, motivo, q })
    })
  }
  if (process.argv.includes('--conferir')) {
    // CI: falha se aparecer questão nova que cita material ausente e ninguém conferiu
    const conferidas = new Set(JSON.parse(readFileSync(join(raiz, 'backend/revisoes/referencias-conferidas.json'), 'utf8')).ids)
    const novas = achados.filter((a) => !conferidas.has(a.id))
    for (const a of novas) console.log(`✗ ${a.id} [${a.motivo}] ${a.q.enunciado.slice(0, 120).replace(/\s+/g, ' ')}`)
    console.log(novas.length ? `${novas.length} questão(ões) citam material que pode não estar no enunciado: desative (desativar.json) ou confira (referencias-conferidas.json)` : 'ok: nenhuma questão nova cita material ausente')
    process.exit(novas.length ? 1 : 0)
  } else if (process.argv.includes('--json')) {
    console.log(JSON.stringify(achados.map((a) => a.id)))
  } else {
    const porOrgao = {}
    const porMotivo = {}
    for (const a of achados) {
      porOrgao[a.q.orgao || '(autoral)'] = (porOrgao[a.q.orgao || '(autoral)'] || 0) + 1
      porMotivo[a.motivo] = (porMotivo[a.motivo] || 0) + 1
    }
    console.log(achados.length, 'questões', porMotivo)
    console.log(Object.entries(porOrgao).sort((a, b) => b[1] - a[1]))
    for (const a of achados) {
      console.log(`${a.id} [${a.motivo}] ${a.q.orgao ?? ''} ${a.q.ano ?? ''} | ${a.q.enunciado.slice(0, 150).replace(/\s+/g, ' ')}`)
    }
  }
}
