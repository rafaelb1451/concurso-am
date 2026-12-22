import type { Jurisprudencia as ItemJurisprudencia } from './api'

const ROTULOS_TIPO: Record<string, string> = {
  sumula_vinculante: 'Súmula vinculante',
  sumula: 'Súmula',
  tese_repercussao_geral: 'Tese de repercussão geral',
  tese_repetitivo: 'Tese em recurso repetitivo',
  orientacao_jurisprudencial: 'Orientação jurisprudencial',
  tese_irr: 'Tese de IRR',
}

/** Rótulo amigável do tipo; tipo desconhecido aparece como veio da API. */
export function rotuloTipo(tipo: string): string {
  return ROTULOS_TIPO[tipo] ?? tipo
}

/** "1234" vira "1.234"; o que não é só número (ex.: "SDI-1-123") fica como está. */
function numeroFormatado(numeroTema: string | null): string | null {
  if (!numeroTema) return null
  const limpo = numeroTema.trim()
  if (!limpo) return null
  return /^\d+$/.test(limpo) ? Number(limpo).toLocaleString('pt-BR') : limpo
}

/**
 * Referência legível do enunciado, do jeito que a banca cita:
 * "Súmula Vinculante 14 — STF", "Tema 1.234 — STJ (recurso repetitivo)",
 * "OJ SDI-1 123 — TST" (de numeroTema "SDI-1-123"), "Tema 45 — TST (IRR)".
 */
export function referenciaJurisprudencia(item: ItemJurisprudencia): string {
  const numero = numeroFormatado(item.numeroTema)
  const comNumero = (base: string) => (numero ? `${base} ${numero}` : base)
  let base: string
  let sufixo = ''
  switch (item.tipo) {
    case 'sumula_vinculante':
      base = comNumero('Súmula Vinculante')
      break
    case 'sumula':
      base = comNumero('Súmula')
      break
    case 'tese_repercussao_geral':
      base = comNumero('Tema')
      sufixo = ' (repercussão geral)'
      break
    case 'tese_repetitivo':
      base = comNumero('Tema')
      sufixo = ' (recurso repetitivo)'
      break
    case 'tese_irr':
      base = comNumero('Tema')
      sufixo = ' (IRR)'
      break
    case 'orientacao_jurisprudencial': {
      // numeroTema vem como "SDI-1-123": órgão julgador + número da OJ.
      const partes = item.numeroTema?.trim().match(/^(.+)-(\d+)$/)
      base = partes
        ? `OJ ${partes[1]} ${Number(partes[2]).toLocaleString('pt-BR')}`
        : comNumero('OJ')
      break
    }
    default:
      base = comNumero(item.tipo)
  }
  return item.tribunal ? `${base} — ${item.tribunal}${sufixo}` : `${base}${sufixo}`
}

type TomSituacao = 'positivo' | 'negativo' | 'atencao' | 'neutro'

export const CLASSES_TOM: Record<TomSituacao, string> = {
  positivo: 'bg-ok-50 text-ok-700 ring-1 ring-inset ring-ok-200',
  negativo: 'bg-err-50 text-err-700 ring-1 ring-inset ring-err-200',
  atencao: 'bg-accent-100 text-accent-800 ring-1 ring-inset ring-accent-200',
  neutro: 'bg-ink-100 text-ink-700 ring-1 ring-inset ring-ink-200',
}

/**
 * Rótulo amigável da situação, sem inventar: valor não mapeado aparece como
 * veio da fonte. `null` quando não há situação para mostrar.
 */
export function rotuloSituacao(situacao: string | null): { rotulo: string; tom: TomSituacao } | null {
  const valor = situacao?.trim()
  if (!valor) return null
  const chave = valor.toLowerCase()
  switch (chave) {
    case 'vigente':
      return { rotulo: 'Vigente', tom: 'positivo' }
    case 'tese_firmada':
      return { rotulo: 'Tese firmada', tom: 'positivo' }
    case 'cancelada':
      return { rotulo: 'Cancelada', tom: 'negativo' }
    case 'revogada':
      return { rotulo: 'Revogada', tom: 'negativo' }
    case 'superada':
    case 'tese_superada':
      return { rotulo: 'Superada', tom: 'negativo' }
    case 'alterada':
      return { rotulo: 'Alterada', tom: 'atencao' }
    case 'tese_firmada_aguardando_publicacao':
      return { rotulo: 'Tese firmada (aguarda publicação)', tom: 'atencao' }
    case 'desafetado_sem_tese':
      return { rotulo: 'Desafetado, sem tese', tom: 'neutro' }
    case 'pendente de publicação':
      return { rotulo: 'Pendente de publicação', tom: 'atencao' }
    case 'revisada':
      return { rotulo: 'Revisada', tom: 'atencao' }
    case 'pendente_questao_juridica':
      return { rotulo: 'Pendente', tom: 'atencao' }
    default:
      break
  }
  // Temas do STF: "Há; Trânsito em Julgado" / "Não há (questão infraconstitucional); …".
  if (chave.endsWith('cancelado')) return { rotulo: 'Cancelado', tom: 'negativo' }
  if (chave.startsWith('não há')) return { rotulo: 'Sem repercussão geral', tom: 'neutro' }
  if (chave.startsWith('há')) return { rotulo: 'Com repercussão geral', tom: 'positivo' }
  return { rotulo: valor, tom: 'neutro' }
}

export function dataFormatada(valor: string | null): string | null {
  if (!valor) return null
  // Data pura (AAAA-MM-DD) é montada no fuso local para não voltar um dia.
  const partes = valor.match(/^(\d{4})-(\d{2})-(\d{2})/)
  const data = partes
    ? new Date(Number(partes[1]), Number(partes[2]) - 1, Number(partes[3]))
    : new Date(valor)
  if (Number.isNaN(data.getTime())) return valor
  return data.toLocaleDateString('pt-BR', { day: '2-digit', month: '2-digit', year: 'numeric' })
}
