/** Mude `id` a cada novidade que valha avisar: o popup volta a aparecer uma vez para cada aluno. */
export type IconeNovidade = 'pdf' | 'gratis' | 'materiais' | 'questoes' | 'checkout'

export const NOVIDADES = {
  id: '2026-12-12',
  itens: [
    {
      icone: 'pdf',
      titulo: 'Baixe as questões em PDF',
      texto: 'Na aba Questões, gere um PDF com a folha de respostas para resolver à mão. Nos planos pagos, ele pode incluir o gabarito comentado.',
    },
    {
      icone: 'gratis',
      titulo: 'Plano gratuito com 10 questões por dia',
      texto: 'O limite diário do plano gratuito agora é de 10 questões, sempre com comentário e gabarito.',
    },
    {
      icone: 'materiais',
      titulo: 'Materiais mais completos',
      texto: 'Cada disciplina tem uma página só, com materiais refeitos com base na lei e no edital.',
    },
    {
      icone: 'questoes',
      titulo: '2.220 questões novas',
      texto: 'Questões de OAB e de professor, todas comentadas.',
    },
    {
      icone: 'checkout',
      titulo: 'Checkout com nome completo',
      texto: 'Ao assinar, informe nome e sobrenome: o meio de pagamento não aceita nome de uma palavra só.',
    },
  ],
}

export const CHAVE_NOVIDADES = 'qb_novidades_visto'
