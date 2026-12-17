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
