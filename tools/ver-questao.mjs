// Mostra o enunciado completo (fim) de questões pelo hash: node tools/ver-questao.mjs <hash...>
import { questoesDoBanco } from './comentarios.mjs'
const b = questoesDoBanco()
for (const h of process.argv.slice(2)) {
  const q = [...b.entries()].find(([k]) => k.startsWith(h))?.[1]
  if (!q) { console.log(h, 'não encontrada'); continue }
  console.log(`## ${h}\n${q.enunciado.slice(-1400)}\n`)
}
