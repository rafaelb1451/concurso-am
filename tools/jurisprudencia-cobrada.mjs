// Criterio da aba Jurisprudencia: so' entra o que e' vigente E e' dos assuntos mais cobrados
// em concurso publico (nao precisa ja' ter caido: vale o assunto).
//
//   - vigente: situacao "vigente", "tese_firmada" ou tema do STF com repercussao geral que nao
//     foi cancelado. Cancelada, revogada, superada, sem tese ou pendente ficam de fora.
//   - mais cobrada: todas as sumulas e sumulas vinculantes (STF, STJ, TST, TSE, STM) mais as
//     teses de repercussao geral e de repetitivos dos assuntos nucleares (penal, processual
//     penal, constitucional, administrativo, ECA, consumidor, execucao penal e militares).
//     Orientacoes jurisprudenciais e teses de IRR do TST ficam de fora.
//   - ano: ano de aprovacao/publicacao do enunciado (as datas vem em formatos variados).
//
// Usado por gerar-seed-jurisprudencia.mjs e por curar-jurisprudencia.mjs.

const NUCLEO = /direito (penal|processual penal|constitucional|administrativo( |$)|da crian|do consumidor)|pena privativa|sistema prisional|execu[cç][aã]o penal/i

export function vigente(registro) {
  const s = (registro.situacao ?? '').trim().toLowerCase()
  return s === 'vigente' || s === 'tese_firmada' || (s.startsWith('há') && !s.includes('cancel'))
}

export function anoDe(registro) {
  const m = String(registro.dataAprovacaoPublicacao ?? '').match(/(?:19|20)\d\d/)
  return m ? Number(m[0]) : null
}

/**
 * Vigentes no tribunal, mas com regra que a lei atual já mudou: fora da consulta e dos cards do aluno.
 * STJ 39, 119 e 194 e STF 494: prescrição de 20 anos, prazo do Código Civil de 1916.
 */
const DEFASADAS = new Set(['STJ|sumula|39', 'STJ|sumula|119', 'STJ|sumula|194', 'STF|sumula|494'])

export function maisCobrada(registro) {
  if (!vigente(registro)) return false
  if (DEFASADAS.has(`${registro.tribunal}|${registro.tipo}|${registro.numeroTema}`)) return false
  if (registro.tipo === 'sumula' || registro.tipo === 'sumula_vinculante') return true
  return registro.tipo.startsWith('tese_re') && NUCLEO.test(registro.materia ?? '')
}

export function curar(registro) {
  return { ...registro, ano: anoDe(registro), maisCobrada: maisCobrada(registro) }
}
