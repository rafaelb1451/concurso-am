import { CHAVE_CONSENTIMENTO } from './consentimento'

/** Mude `id` a cada novidade que valha avisar: o popup volta a aparecer uma vez para cada aluno. */
export type IconeNovidade = 'comentarios' | 'termos'

export const NOVIDADES = {
  id: '2026-12-17',
  itens: [
    {
      icone: 'comentarios',
      titulo: 'Comentários nas questões',
      texto: 'Depois de responder, deixe um macete ou o fundamento, responda colegas e curta os comentários úteis.',
    },
    {
      icone: 'termos',
      titulo: 'Termos e privacidade atualizados',
      texto: 'Incluímos as regras para os comentários. Eles aparecem com seu primeiro nome e a inicial do sobrenome.',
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
