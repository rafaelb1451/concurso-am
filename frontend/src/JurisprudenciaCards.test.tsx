import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { expect, it, vi } from 'vitest'
import type { Jurisprudencia as Item } from './api'
import Jurisprudencia from './Jurisprudencia'
import JurisprudenciaCards from './JurisprudenciaCards'
import { jsonResponse, mockFetch } from './test/fixtures'

const cards = [1, 2, 3, 4].map(
  (n) =>
    ({
      id: n, tribunal: 'STJ', tipo: 'sumula', numeroTema: String(n), enunciado: `Enunciado ${n}`,
      situacao: 'vigente', dataAprovacaoPublicacao: null, ano: 2020, materia: 'Direito Penal',
      observacoes: null, fonteUrl: null,
    }) as unknown as Item,
)

it('mostra três cards, troca a cada giro e devolve o card tocado', async () => {
  const onAbrir = vi.fn()
  const { rerender } = render(<JurisprudenciaCards cards={cards} giro={0} onAbrir={onAbrir} onFechar={vi.fn()} />)
  expect(screen.getAllByRole('listitem')).toHaveLength(3)
  await userEvent.click(screen.getByRole('button', { name: /Enunciado 1/ }))
  expect(onAbrir).toHaveBeenCalledWith(cards[0], cards)
  rerender(<JurisprudenciaCards cards={cards} giro={1} onAbrir={onAbrir} onFechar={vi.fn()} />)
  expect(screen.getByText('Enunciado 4')).toBeInTheDocument()
})

it('sem cards não ocupa espaço, e o X avisa para esconder', async () => {
  const onFechar = vi.fn()
  const { container, rerender } = render(<JurisprudenciaCards cards={[]} giro={0} onAbrir={vi.fn()} onFechar={onFechar} />)
  expect(container).toBeEmptyDOMElement()
  rerender(<JurisprudenciaCards cards={cards} giro={0} onAbrir={vi.fn()} onFechar={onFechar} />)
  await userEvent.click(screen.getByRole('button', { name: 'Esconder os cards de jurisprudência' }))
  expect(onFechar).toHaveBeenCalledOnce()
})

it('a aba já abre no enunciado do card tocado em outra tela', async () => {
  window.scrollTo = vi.fn() as unknown as typeof window.scrollTo
  mockFetch((url) =>
    url.includes('/vitrine')
      ? jsonResponse(cards)
      : url.includes('/filtros')
        ? jsonResponse({ total: 4, tribunais: [], tipos: [], materias: [], situacoes: [], anos: [] })
        : jsonResponse({ itens: cards, total: 4, pagina: 0, tamanho: 20, totalPaginas: 1 }),
  )
  render(<Jurisprudencia estudoInicial={{ item: cards[1], baralho: cards }} />)
  expect(await screen.findByRole('heading', { name: 'Súmula 2 — STJ' })).toBeInTheDocument()
  expect(screen.getByRole('button', { name: /Voltar aos cards/ })).toBeInTheDocument()
  vi.unstubAllGlobals()
})
