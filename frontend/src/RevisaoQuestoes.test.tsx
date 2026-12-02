import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import type { PaginaRevisao } from './api'
import RevisaoQuestoes from './RevisaoQuestoes'
import { jsonResponse, mockFetch, question } from './test/fixtures'

afterEach(() => vi.unstubAllGlobals())

const pagina: PaginaRevisao = {
  itens: [
    {
      questaoId: 7,
      materia: 'Direito Penal',
      assunto: 'Teoria do crime',
      banca: 'FGV',
      ano: 2022,
      orgao: 'PC-AM',
      enunciado: 'Sobre o crime impossível, assinale a correta.',
      tentativas: 2,
      acertos: 0,
      ultimaAcertou: false,
      ultimaEm: '2026-12-01T12:00:00Z',
      duvida: false,
      ativa: true,
      noEscopo: true,
    },
  ],
  total: 1,
  pagina: 0,
  tamanho: 20,
  contagens: { todas: 3, acertei: 2, errei: 1, duvida: 0, erreiAlgumaVez: 1 },
  materias: ['Direito Penal'],
}

describe('RevisaoQuestoes', () => {
  it('mostra as erradas, abre o gabarito, marca dúvida e refaz', async () => {
    const user = userEvent.setup()
    const chamadas: { url: string; metodo?: string; corpo?: string }[] = []
    mockFetch((url, init) => {
      chamadas.push({ url, metodo: init?.method, corpo: init?.body as string | undefined })
      if (url.startsWith('/api/revisao-questoes?')) return jsonResponse(pagina)
      if (url === '/api/revisao-questoes/7') {
        return jsonResponse({
          questao: question({ id: 7, alternativas: ['Alfa', 'Beta', 'Gama'] }),
          correta: 2,
          gabarito: 'C',
          explicacao: 'Comentário do crime impossível.',
          fundamento: 'CP, art. 17',
          duvida: false,
          tentativas: [{ escolhida: 0, letra: 'A', acertou: false, em: '2026-12-01T12:00:00Z' }],
        })
      }
      if (url === '/api/questoes/7/duvida') return jsonResponse({ duvida: true })
      if (url === '/api/revisao-questoes/refazer') return jsonResponse([question({ id: 7 })])
      throw new Error(`rota não mockada: ${url}`)
    })
    const refazer = vi.fn()
    render(<RevisaoQuestoes concursos={[{ id: 'TODOS', total: 0 }]} onRefazer={refazer} />)

    expect(await screen.findByText('Sobre o crime impossível, assinale a correta.')).toBeInTheDocument()
    expect(screen.getByRole('tab', { name: /^Errei/ })).toHaveAttribute('aria-selected', 'true')

    await user.click(screen.getByRole('button', { name: 'Ver resposta e comentário' }))
    expect(await screen.findByText('Comentário do crime impossível.')).toBeInTheDocument()
    expect(screen.getByText('Gabarito')).toBeInTheDocument()
    expect(screen.getByText('Sua última resposta')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Marcar dúvida' }))
    await waitFor(() => expect(chamadas.some((c) => c.url === '/api/questoes/7/duvida' && c.metodo === 'PUT')).toBe(true))

    await user.click(screen.getByRole('button', { name: /Refazer agora/ }))
    await waitFor(() => expect(refazer).toHaveBeenCalled())
    const corpo = JSON.parse(chamadas.find((c) => c.url === '/api/revisao-questoes/refazer')?.corpo ?? '{}')
    expect(corpo).toMatchObject({ status: 'ERREI', quantidade: 10, embaralhar: true })
  })
})
