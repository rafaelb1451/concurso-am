// Comentários das questões de prova oficial (que chegam sem explicação).
//
//   node tools/comentarios.mjs status                 quantas faltam, por prova
//   node tools/comentarios.mjs listar [qtd] [filtro]  próximas sem comentário (filtro casa com a
//                                                     origem "ÓRGÃO cargo", ex.: "PC-AM Escrivão")
//
// Arquivo de trabalho: backend/comentarios/*.json, array de
//   { "h": "<hash do enunciado>", "c": <índice da correta>, "e": "Gabarito: X. ..." }
// O hash é a chave (não muda quando o seed-extra cresce). `node tools/revisoes.mjs montar` valida
// (hash existe, gabarito bate, a letra citada é a correta) e leva para o seed-revisoes.json, que o
// RevisaoLoader aplica em todo boot — vale para questão já importada e para as que ainda vão entrar.
import { readFileSync, readdirSync, existsSync } from 'node:fs'
import { createHash } from 'node:crypto'
import { dirname, join } from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'
import { unificar } from './unificar-materias.mjs'

const raiz = join(dirname(fileURLToPath(import.meta.url)), '..')
const res = join(raiz, 'backend/src/main/resources')
export const dirComentarios = join(raiz, 'backend/comentarios')

export const hashDe = (t) => createHash('sha256').update(t.normalize('NFD').replace(/\p{M}/gu, '').toLowerCase()
  .replace(/[^a-z0-9 ]/g, ' ').replace(/\s+/g, ' ').trim(), 'utf8').digest().subarray(0, 16).toString('hex')

/** Questões que existem no banco (primeira ocorrência por hash), ativas, com origem. */
/** Questões ativas por hash, com a matéria já unificada (backend/revisoes/unificar-materias.json). */
export function questoesDoBanco({ unificado = true } = {}) {
  const completo = JSON.parse(readFileSync(join(res, 'seed-completo.json'), 'utf8'))
  const extra = JSON.parse(readFileSync(join(res, 'seed-extra.json'), 'utf8'))
  const rev = existsSync(join(res, 'seed-revisoes.json'))
    ? JSON.parse(readFileSync(join(res, 'seed-revisoes.json'), 'utf8')) : []
  const fora = new Set(rev.filter((r) => r.ativa === false).map((r) => r.hash))
  const banco = new Map()
  for (const q of [...completo, ...extra]) {
    const h = hashDe(q.enunciado)
    if (banco.has(h) || fora.has(h)) continue
    const novo = unificado ? unificar(q.materia, q.assunto) : null
    banco.set(h, novo ? { ...q, ...novo } : q)
  }
  return banco
}

export function comentariosEscritos() {
  const m = new Map()
  if (!existsSync(dirComentarios)) return m
  for (const nome of readdirSync(dirComentarios).filter((n) => n.endsWith('.json')).sort()) {
    for (const item of JSON.parse(readFileSync(join(dirComentarios, nome), 'utf8'))) {
      m.set(item.h, { ...item, arquivo: nome })
    }
  }
  return m
}

const origem = (q) => q.orgao ? `${q.orgao} ${q.cargo ?? ''}`.trim() : (q.fundamento ?? '')
// prioridade: público-alvo primeiro
const PESO = (q) => /PM-AM|PC-AM|Polícia (Militar|Civil) do Amazonas/.test(origem(q) + q.fundamento) ? 0
  : /^P[CM]-|^CBM-|SSP/.test(origem(q)) ? 1 : 2

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const [, , cmd, a1, a2] = process.argv
  const banco = questoesDoBanco()
  const feitos = comentariosEscritos()
  const falta = [...banco.entries()]
    .filter(([h, q]) => !(q.explicacao ?? '').trim() && !feitos.has(h))
    .sort((x, y) => PESO(x[1]) - PESO(y[1]) || origem(x[1]).localeCompare(origem(y[1])))
  if (cmd === 'status') {
    const total = [...banco.values()].length
    const com = total - falta.length
    console.log(`questões ativas: ${total} · comentadas: ${com} (${(100 * com / total).toFixed(1)}%) · faltam: ${falta.length}`)
    const por = {}
    for (const [, q] of falta) por[origem(q)] = (por[origem(q)] ?? 0) + 1
    for (const [k, n] of Object.entries(por).sort((a, b) => b[1] - a[1])) console.log(String(n).padStart(5), k)
  } else if (cmd === 'listar') {
    const lista = falta.filter(([, q]) => !a2 || origem(q).includes(a2)).slice(0, Number(a1 ?? 10))
    for (const [h, q] of lista) {
      console.log(`\n## ${h} | ${origem(q)} | ${q.materia} / ${q.assunto} | gabarito ${'ABCDE'[q.correta]} (c=${q.correta})`)
      console.log(q.enunciado.replace(/\s+/g, ' '))
      q.alternativas.forEach((x, i) => console.log(`${'ABCDE'[i]}${i === q.correta ? '*' : ' '} ${x.replace(/\s+/g, ' ')}`))
    }
  } else {
    console.log('uso: node tools/comentarios.mjs status | listar [qtd] [filtro]')
  }
}
