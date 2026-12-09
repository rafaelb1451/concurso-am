// Unifica nomes de matéria que são a mesma disciplina ("Noções de Contabilidade" e "Contabilidade")
// ou que juntam duas ("Direito Penal e Processual Penal").
//
//   node tools/unificar-materias.mjs            contagem por matéria antes e depois
//
// As regras ficam em backend/revisoes/unificar-materias.json:
//   { "de": "Noções de Contabilidade", "para": "Contabilidade" }            renomeia tudo
//   { "de": "...", "assuntos": { "Inquérito policial": "Direito Processual Penal" } }  separa
//   "renomearAssunto": { "antigo": "novo" }                                  opcional
// Os seeds não mudam: o `montar` do revisoes.mjs leva a matéria nova ao seed-revisoes.json e o
// RevisaoLoader aplica em todo boot. Regra nova que mude tópico de edital precisa de migration para
// levar o progresso do aluno à chave nova (exemplo: V14).
import { readFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const raiz = join(dirname(fileURLToPath(import.meta.url)), '..')
const regras = new Map(JSON.parse(readFileSync(join(raiz, 'backend/revisoes/unificar-materias.json'), 'utf8'))
  .map((r) => [r.de, r]))

/** Matéria e assunto unificados; devolve null se nenhuma regra se aplica. */
export function unificar(materia, assunto) {
  const r = regras.get(materia)
  if (!r) return null
  const para = r.para ?? r.assuntos[assunto]
  if (!para) throw new Error(`unificar-materias.json: "${materia}" não diz para onde vai o assunto "${assunto}"`)
  if (regras.has(para)) throw new Error(`unificar-materias.json: "${para}" também é origem de outra regra`)
  return { materia: para, assunto: r.renomearAssunto?.[assunto] ?? assunto }
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  // sem await no topo: comentarios.mjs importa este arquivo
  import('./comentarios.mjs').then(({ questoesDoBanco }) => {
    const antes = {}
    const depois = {}
    for (const q of questoesDoBanco({ unificado: false }).values()) {
      const m = unificar(q.materia, q.assunto)?.materia ?? q.materia
      antes[q.materia] = (antes[q.materia] ?? 0) + 1
      depois[m] = (depois[m] ?? 0) + 1
    }
    for (const m of new Set([...Object.keys(antes), ...Object.keys(depois)])) {
      if (antes[m] !== depois[m]) console.log(`${m}: ${antes[m] ?? 0} -> ${depois[m] ?? 0}`)
    }
    console.log(`matérias: ${Object.keys(antes).length} -> ${Object.keys(depois).length}`)
  })
}
