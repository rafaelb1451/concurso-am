// Lista questões ativas ainda sem comentário, para escrever os arquivos de backend/comentarios.
//   node tools/listar-sem-comentario.mjs <filtro> [quantidade=25] [maxEnunciado=900]
// O filtro casa (sem diferenciar maiúsculas) com órgão, cargo, matéria, assunto ou certame.
import { questoesDoBanco, comentariosEscritos } from './comentarios.mjs'

const [filtro = '', qtd = '25', max = '900'] = process.argv.slice(2)
const f = filtro.toLowerCase()
const feitos = comentariosEscritos()
const letras = 'ABCDE'
let n = 0
for (const [hash, q] of questoesDoBanco()) {
  if (q.explicacao && q.origem !== 'PROVA') continue
  if (feitos.has(hash)) continue
  if (q.origem === 'PROVA' && q.explicacao) continue
  const alvo = [q.orgao, q.cargo, q.materia, q.assunto, ...(q.concursos || [])].join(' ').toLowerCase()
  if (f && !alvo.includes(f)) continue
  const en = q.enunciado.length > Number(max) ? '…' + q.enunciado.slice(-Number(max)) : q.enunciado
  console.log(`## ${hash} | ${q.assunto} | ${q.banca} ${q.orgao} ${q.ano} | gab ${letras[q.correta]} (c=${q.correta})`)
  console.log(en)
  q.alternativas.forEach((a, i) => console.log(`${letras[i]}${i === q.correta ? '*' : ' '} ${a}`))
  if (++n >= Number(qtd)) break
}
if (n === 0) console.log('(nada pendente para esse filtro)')
