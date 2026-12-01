// Soma etiquetas de certame a questões de outras provas cujo conteúdo cai no edital do certame.
//
// Ex.: questão FGV de Direito Penal da PC-RJ também serve para quem estuda para a PC-AM. Os
// seeds só inserem, então a etiqueta extra vai para backend/src/main/resources/seed-certames.json,
// aplicado em todo boot pelo CertameLoader (só acrescenta, nunca remove).
//
//   node tools/mapear-certames.mjs          -> grava o arquivo e mostra a contagem por certame
//   node tools/mapear-certames.mjs --seco   -> só mostra a contagem
//
// Critério: matéria que consta do edital e, para PM-AM e PC-AM, a mesma banca (FGV).
// Questões desativadas e matérias fora do edital ficam de fora.
import { writeFileSync } from 'node:fs'
import { join, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
import { questoesDoBanco } from './comentarios.mjs'

const raiz = join(dirname(fileURLToPath(import.meta.url)), '..')
const saida = join(raiz, 'backend/src/main/resources/seed-certames.json')

// Matérias do edital de cada certame (nomes como estão no banco).
const EDITAIS = {
  'PC-AM': {
    bancas: ['FGV'],
    materias: [
      'Língua Portuguesa', 'Raciocínio Lógico-Matemático', 'Noções de Informática',
      'Direito Constitucional', 'Direito Administrativo', 'Direito Penal', 'Direito Processual Penal',
      'Direito Penal e Processual Penal', 'Legislação Penal Especial', 'Direitos Humanos',
      'Medicina Legal', 'Criminologia',
    ],
  },
  'PM-AM': {
    bancas: ['FGV'],
    materias: [
      'Língua Portuguesa', 'Raciocínio Lógico-Matemático', 'Noções de Informática',
      'Direito Constitucional', 'Direitos Humanos', 'Direito Penal', 'Direito Penal Militar',
      'Direito Processual Penal Militar', 'História do Amazonas', 'Geografia do Amazonas',
      'História e Geografia do Amazonas',
    ],
  },
  // CREA-AM (banca ACCESS): conhecimentos gerais do edital. Questões da ACCESS são raras;
  // aceita qualquer banca, porque o conteúdo de Português, RLM, Informática e Administrativo
  // é o mesmo. A legislação profissional vem das provas de conselhos (lote crea-normas).
  'CREA-AM': {
    bancas: null,
    materias: [
      'Língua Portuguesa', 'Raciocínio Lógico-Matemático', 'Noções de Informática', 'Direito Administrativo',
    ],
  },
}

const seco = process.argv.includes('--seco')
const banco = [...questoesDoBanco().entries()]
const etiquetas = []
const antes = {}
const depois = {}
for (const [hash, q] of banco) {
  const atuais = q.concursos && q.concursos.length ? q.concursos : ['PM-AM', 'PC-AM']
  for (const c of atuais) antes[c] = (antes[c] || 0) + 1
  const novos = []
  for (const [cert, ed] of Object.entries(EDITAIS)) {
    if (atuais.includes(cert)) continue
    if (ed.bancas && !ed.bancas.includes(q.banca)) continue
    if (!ed.materias.includes(q.materia)) continue
    novos.push(cert)
  }
  for (const c of [...atuais, ...novos]) depois[c] = (depois[c] || 0) + 1
  if (novos.length) etiquetas.push({ hash, concursos: novos })
}

for (const cert of Object.keys(EDITAIS)) {
  console.log(`${cert.padEnd(8)} ${String(antes[cert] || 0).padStart(5)} -> ${String(depois[cert] || 0).padStart(5)}`)
}
console.log(`${etiquetas.length} questões ganham etiqueta`)
if (!seco) {
  writeFileSync(saida, JSON.stringify(etiquetas) + '\n')
  console.log(`gravado: ${saida}`)
}
