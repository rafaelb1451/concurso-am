// Remove do enunciado o lixo que a extração do caderno grudou no texto (cabeçalho da prova,
// marca "FGV Conhecimento", aviso "o texto a seguir refere-se às N próximas questões", que não faz
// sentido com a questão isolada). Grava backend/revisoes/enunciados.json ({ id: textoLimpo }), que o
// `revisoes.mjs montar` leva ao seed-revisoes; o RevisaoLoader troca o texto sem mudar o hash.
//
//   node tools/limpar-enunciados.mjs          mostra o que mudaria
//   node tools/limpar-enunciados.mjs gravar   grava o arquivo
import { readFileSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const raiz = join(dirname(fileURLToPath(import.meta.url)), '..')
const res = join(raiz, 'backend/src/main/resources')
const seeds = {
  c: JSON.parse(readFileSync(join(res, 'seed-completo.json'), 'utf8')),
  e: JSON.parse(readFileSync(join(res, 'seed-extra.json'), 'utf8')),
}

const REGRAS = [
  [/\bFGV Conhecimento\b/g, ' '],
  [/CONCURSO PARA CABO DA POL[IÍ]CIA MILITAR DO ESTADO DE S[AÃ]O(?:\s+PAULO)?/g, ' '],
  [/Cadete BM do 1º ano do Curso de Formação de Oficiais\s+O\s+–\s+CBMERJ/g, ' '],
  [/Atenção:\s*o texto a seguir refere-se às \S+ próximas questões\.?/gi, 'Leia o texto a seguir.'],
  [/ATENÇÃO:\s*o enunciado a seguir refere-se às \S+ próximas questões\.?/gi, 'Leia o texto a seguir.'],
  [/^AS - SSPAM\s+/, ''],
]

export function limpar(texto) {
  let t = texto
  for (const [re, sub] of REGRAS) t = t.replace(re, sub)
  return t.replace(/[ \t]{2,}/g, ' ').replace(/^\s+/, '').replace(/\s+$/, '')
}

/** Correções pontuais que a regra geral não cobre (fragmento de outra questão no início). */
const MANUAIS = {
  e3651: 'Assinale a frase que mostra uma inadequação semântica entre as palavras sublinhadas.',
}

/** Textos-base recuperados dos cadernos oficiais (backend/revisoes/textos-base.json). */
export function textosBase() {
  const arq = join(raiz, 'backend/revisoes/textos-base.json')
  try {
    return JSON.parse(readFileSync(arq, 'utf8'))
  } catch {
    return { textos: {}, questoes: {} }
  }
}

/**
 * Correções pontuais em arquivo (backend/revisoes/enunciados-manuais.json, { id: texto }): texto-base
 * que a extração grudou na questão errada, fragmento de outra questão. Vencem a regra geral.
 */
function manuaisDoArquivo() {
  try {
    const { enunciados } = JSON.parse(readFileSync(join(raiz, 'backend/revisoes/enunciados-manuais.json'), 'utf8'))
    return enunciados ?? {}
  } catch {
    return {}
  }
}

export function enunciadosLimpos() {
  const saida = {}
  for (const [p, arr] of Object.entries(seeds)) {
    arr.forEach((q, i) => {
      const novo = limpar(q.enunciado || '')
      if (novo !== q.enunciado && novo.length >= 20) saida[p + i] = novo
    })
  }
  Object.assign(saida, MANUAIS, manuaisDoArquivo())
  const { textos, questoes } = textosBase()
  for (const [id, chaves] of Object.entries(questoes)) {
    const q = seeds[id[0]][Number(id.slice(1))]
    const base = chaves.map((c) => {
      if (!textos[c]) throw new Error(`texto-base inexistente: ${c}`)
      return textos[c]
    })
    saida[id] = [...base, limpar(saida[id] ?? q.enunciado)].join('\n\n')
  }
  return saida
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const mudancas = enunciadosLimpos()
  const ids = Object.keys(mudancas)
  for (const id of ids.slice(0, 8)) console.log(id, '→', mudancas[id].slice(0, 120))
  console.log(`${ids.length} enunciados limpos`)
  if (process.argv[2] === 'gravar') {
    writeFileSync(join(raiz, 'backend/revisoes/enunciados.json'), JSON.stringify(mudancas, null, 1) + '\n')
  }
}
