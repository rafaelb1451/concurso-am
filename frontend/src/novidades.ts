import { CHAVE_CONSENTIMENTO } from './consentimento'

/** Mude `id` a cada novidade que valha avisar: o popup volta a aparecer uma vez para cada aluno. */
export type IconeNovidade = 'jurisprudencia' | 'questoes'

export const NOVIDADES = {
  id: '2026-12-18',
  itens: [
    {
      icone: 'jurisprudencia',
      titulo: 'Nova aba: Jurisprudência',
      texto:
        'Mais de 2.500 súmulas e teses vigentes dos assuntos mais cobrados em concursos (STF, STJ, TST, TSE e STM), separadas por ano e com link para a fonte oficial.',
    },
    {
      icone: 'questoes',
      titulo: 'Banco de questões ampliado',
      texto:
        'Mais de 3.800 questões novas, com foco em jurisprudência, cada uma com comentário e fundamento. Confira sempre a situação do enunciado antes de usar como base.',
    },
  ],
}

export const CHAVE_NOVIDADES = 'qb_novidades_visto'

/**
 * Este navegador já esteve no site antes destas novidades? Só olha o que já estava guardado
 * (aviso de cookies ou popup anterior), sem gravar nada. Chamar antes de a pessoa responder o
 * aviso desta visita.
 */
export function visitouAntes(): boolean {
  try {
    const visto = localStorage.getItem(CHAVE_NOVIDADES)
    if (visto) return visto !== NOVIDADES.id
    const c = JSON.parse(localStorage.getItem(CHAVE_CONSENTIMENTO) ?? 'null') as {
      versao?: number
      em?: number
    } | null
    return !!c && ((c.versao ?? 0) < 2 || (c.em ?? 0) < Date.parse(NOVIDADES.id))
  } catch {
    return false
  }
}
