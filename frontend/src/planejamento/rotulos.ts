import type { AreaEdital, EscolaridadeEdital, SituacaoEdital, StatusTopico, TipoTarefa } from '../api'

export const AREAS: Record<AreaEdital, string> = {
  POLICIAL: 'Policial',
  FISCAL: 'Fiscal',
  SAUDE: 'Saúde',
  EDUCACAO: 'Educação',
  TRIBUNAIS: 'Tribunais e Defensoria',
  LEGISLATIVO: 'Legislativo',
  PREVIDENCIA: 'Previdência',
  CONSELHOS: 'Conselhos profissionais',
  ADMINISTRATIVA: 'Administrativa',
}

export const SITUACOES: Record<SituacaoEdital, string> = {
  ABERTO: 'Inscrições abertas',
  PREVISTO: 'Edital previsto',
  AUTORIZADO: 'Concurso autorizado',
  ENCERRADO: 'Inscrições encerradas',
  A_CONFIRMAR: 'Datas a confirmar',
}

export const ESCOLARIDADES: Record<EscolaridadeEdital, string> = {
  MEDIO: 'Nível médio',
  SUPERIOR: 'Nível superior',
  MEDIO_SUPERIOR: 'Médio e superior',
}

export const STATUS_TOPICO: Record<StatusTopico, string> = {
  NAO_INICIADO: 'Não iniciado',
  ESTUDANDO: 'Estudando',
  ESTUDADO: 'Estudado',
}

export const TIPOS_TAREFA: Record<TipoTarefa, string> = {
  TEORIA: 'Teoria',
  QUESTOES: 'Questões',
  REVISAO: 'Revisão',
}

export const DIAS_SEMANA = ['Segunda', 'Terça', 'Quarta', 'Quinta', 'Sexta', 'Sábado', 'Domingo']

export const UFS = ['AM', 'AC', 'AP', 'PA', 'RO', 'RR', 'TO', 'BR']

/** "2026-12-07" -> "07/12/2026" (sem passar por Date, que aplicaria fuso). */
export function dataBr(iso: string | null | undefined): string {
  if (!iso) return '—'
  const [a, m, d] = iso.split('-')
  return `${d}/${m}/${a}`
}

/** "2026-12-07" -> "seg., 07/12". */
export function diaCurto(iso: string): string {
  const [a, m, d] = iso.split('-').map(Number)
  const semana = new Date(Date.UTC(a, m - 1, d)).getUTCDay()
  const nomes = ['dom.', 'seg.', 'ter.', 'qua.', 'qui.', 'sex.', 'sáb.']
  return `${nomes[semana]}, ${String(d).padStart(2, '0')}/${String(m).padStart(2, '0')}`
}

export function duracao(minutos: number): string {
  if (minutos < 60) return `${minutos} min`
  const h = Math.floor(minutos / 60)
  const m = minutos % 60
  return m === 0 ? `${h} h` : `${h} h ${m} min`
}

export function cronometro(segundos: number): string {
  const h = Math.floor(segundos / 3600)
  const m = Math.floor((segundos % 3600) / 60)
  const s = segundos % 60
  const mm = String(m).padStart(2, '0')
  const ss = String(s).padStart(2, '0')
  return h > 0 ? `${h}:${mm}:${ss}` : `${mm}:${ss}`
}
