import { CHAVE_CONSENTIMENTO } from './consentimento'

/** Mude `id` a cada novidade que valha avisar: o popup volta a aparecer uma vez para cada aluno. */
export type IconeNovidade = 'jurisprudencia' | 'questoes' | 'discursiva'

export const NOVIDADES = {
  id: '2026-12-21',
  itens: [
    {
      icone: 'discursiva',
      titulo: 'Nova aba: Discursiva',
      texto:
        'Treine redação, questão discursiva e situação-problema com limite de linhas, compare com o espelho e avalie seu texto por critério. Há temas para ANPD, PM-AM, PC-AM, PF, PRF e outros certames.',
    },
    {
      icone: 'questoes',
      titulo: 'ANPD e banco ampliado',
      texto:
        'O concurso da ANPD entrou no app, com itens de certo ou errado sobre LGPD, ECA Digital e Marco Civil. O banco passou de 30 mil questões comentadas.',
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
