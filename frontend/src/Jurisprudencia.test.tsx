import { act, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import type { FiltrosJurisprudencia, Jurisprudencia as Item, PaginaJurisprudencias } from './api'
import Jurisprudencia, { referenciaJurisprudencia, rotuloSituacao } from './Jurisprudencia'
import { INTERVALO_VITRINE } from './JurisprudenciaVitrine'
import { jsonResponse, mockFetch } from './test/fixtures'

afterEach(() => vi.unstubAllGlobals())

const filtros: FiltrosJurisprudencia = {
  total: 42,
  tribunais: [
    { valor: 'STF', total: 20 },
    { valor: 'STJ', total: 15 },
    { valor: 'TST', total: 7 },
  ],
  tipos: [
    { valor: 'sumula_vinculante', total: 5 },
    { valor: 'sumula', total: 10 },
    { valor: 'tese_repetitivo', total: 12 },
    { valor: 'orientacao_jurisprudencial', total: 8 },
    { valor: 'tese_irr', total: 7 },
  ],
  materias: [
    { valor: 'Direito Penal', total: 10 },
    { valor: 'Direito do Trabalho', total: 8 },
  ],
  anos: [
    { valor: '2024', total: 3 },
    { valor: '2009', total: 2 },
  ],
  situacoes: [
    { valor: 'vigente', total: 30 },
    { valor: 'cancelada', total: 5 },
    { valor: 'Não há (questão infraconstitucional); Trânsito em Julgado', total: 4 },
  ],
}

function item(parcial: Partial<Item> & Pick<Item, 'id'>): Item {
  return {
    tribunal: 'STF',
    tipo: 'sumula',
    numeroTema: '1',
    materia: 'Direito Penal',
    enunciado: 'Enunciado de teste.',
    situacao: 'vigente',
    dataAprovacaoPublicacao: null,
    fonteUrl: 'https://example.com/fonte-oficial',
    observacoes: null,
    ano: 2024,
    ...parcial,
  }
}

const paginaInicial: PaginaJurisprudencias = {
  itens: [
    item({
      id: 1,
      tipo: 'sumula_vinculante',
      numeroTema: '14',
      enunciado: 'Enunciado da súmula vinculante quatorze.',
      dataAprovacaoPublicacao: '2009-02-02',
      ano: 2009,
    }),
    item({
      id: 2,
      numeroTema: '736',
      enunciado: 'Enunciado cancelado de teste.',
      situacao: 'cancelada',
      observacoes: 'Cancelada pelo tribunal.',
    }),
    item({
      id: 3,
      tribunal: 'TST',
      tipo: 'orientacao_jurisprudencial',
      numeroTema: 'SDI-1-123',
      materia: 'Direito do Trabalho',
      enunciado: 'Enunciado da orientação jurisprudencial.',
    }),
    item({
      id: 4,
      tribunal: 'STJ',
      tipo: 'tese_repetitivo',
      numeroTema: '1234',
      enunciado: 'Tese firmada em recurso repetitivo.',
      situacao: 'tese_firmada',
    }),
  ],
  total: 42,
  pagina: 0,
  tamanho: 20,
  totalPaginas: 3,
}

let vitrine: Item[] = []

afterEach(() => {
  vitrine = []
  vi.useRealTimers()
})

function montar() {
  const chamadas: string[] = []
  mockFetch((url) => {
    chamadas.push(url)
    if (url === '/api/jurisprudencias/filtros') return jsonResponse(filtros)
    if (url.startsWith('/api/jurisprudencias/vitrine')) return jsonResponse(vitrine)
    if (url.startsWith('/api/jurisprudencias?') && url.includes('tamanho=6')) {
      return jsonResponse({ ...paginaInicial, itens: [] })
    }
    if (url.startsWith('/api/jurisprudencias?')) {
      const params = new URLSearchParams(url.split('?')[1])
      if (params.get('q') === 'nada-aqui') {
        return jsonResponse({ itens: [], total: 0, pagina: 0, tamanho: 20, totalPaginas: 0 })
      }
      if (params.get('tribunal') === 'STF') {
        return jsonResponse({ ...paginaInicial, itens: [paginaInicial.itens[0]], total: 20, totalPaginas: 1 })
      }
      if (params.get('pagina') === '1') {
        return jsonResponse({
          itens: [
            item({
              id: 5,
              tribunal: 'TST',
              tipo: 'tese_irr',
              numeroTema: '45',
              materia: 'Direito do Trabalho',
              enunciado: 'Tese de IRR da segunda página.',
              situacao: 'tese_firmada',
            }),
          ],
          total: 42,
          pagina: 1,
          tamanho: 20,
          totalPaginas: 3,
        })
      }
      return jsonResponse(paginaInicial)
    }
    throw new Error(`rota não mockada: ${url}`)
  })
  render(<Jurisprudencia />)
  return chamadas
}

describe('Jurisprudencia', () => {
  it('renderiza os enunciados com referência formatada, situação e fonte oficial', async () => {
    montar()

    expect(await screen.findByText('Enunciado da súmula vinculante quatorze.')).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Súmula Vinculante 14 — STF' })).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Súmula 736 — STF' })).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'OJ SDI-1 123 — TST' })).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Tema 1.234 — STJ (recurso repetitivo)' })).toBeInTheDocument()

    expect(screen.getByText('Cancelada')).toBeInTheDocument()
    expect(screen.getAllByText('Vigente').length).toBeGreaterThan(0)
    expect(screen.getByText('Tese firmada')).toBeInTheDocument()
    expect(screen.getByText(/Aprovação\/publicação: 02\/02\/2009/)).toBeInTheDocument()
    expect(screen.getByText('Cancelada pelo tribunal.')).toBeInTheDocument()
    expect(screen.getByText('42 enunciados')).toBeInTheDocument()

    const fontes = screen.getAllByRole('link', { name: /Fonte oficial/ })
    expect(fontes[0]).toHaveAttribute('href', 'https://example.com/fonte-oficial')
    expect(fontes[0]).toHaveAttribute('target', '_blank')
    expect(fontes[0]).toHaveAttribute('rel', 'noreferrer')

    // selects populados de /filtros, com contagens e rótulos amigáveis
    expect(screen.getByRole('option', { name: 'STF (20)' })).toBeInTheDocument()
    expect(screen.getByRole('option', { name: 'Súmula vinculante (5)' })).toBeInTheDocument()
    expect(screen.getByRole('option', { name: '2024 (3)' })).toBeInTheDocument()
    // separado por ano: o cabeçalho do ano aparece quando muda
    expect(screen.getByText('2024', { selector: 'li' })).toBeInTheDocument()
    expect(screen.getByText('2009', { selector: 'li' })).toBeInTheDocument()
  })

  it('filtra por tribunal voltando para a primeira página', async () => {
    const user = userEvent.setup()
    const chamadas = montar()
    await screen.findByText('Enunciado da orientação jurisprudencial.')

    await user.selectOptions(screen.getByLabelText('Tribunal'), 'STF')

    await waitFor(() =>
      expect(chamadas.some((url) => url.includes('tribunal=STF') && url.includes('pagina=0'))).toBe(true),
    )
    await waitFor(() =>
      expect(screen.queryByText('Enunciado da orientação jurisprudencial.')).not.toBeInTheDocument(),
    )
    expect(screen.getByText('20 enunciados')).toBeInTheDocument()
  })

  it('busca no enunciado com debounce e mostra o estado vazio', async () => {
    const user = userEvent.setup()
    const chamadas = montar()
    await screen.findByText('Enunciado da súmula vinculante quatorze.')

    await user.type(screen.getByLabelText('Buscar no enunciado'), 'nada-aqui')

    expect(await screen.findByText('Nenhum enunciado encontrado')).toBeInTheDocument()
    expect(chamadas.some((url) => url.includes('q=nada-aqui') && url.includes('pagina=0'))).toBe(true)
  })

  it('pagina com anterior/próxima', async () => {
    const user = userEvent.setup()
    montar()
    await screen.findByText('Enunciado da súmula vinculante quatorze.')
    expect(screen.getByText('Página 1 de 3')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Anterior' })).toBeDisabled()

    await user.click(screen.getByRole('button', { name: 'Próxima' }))
    expect(await screen.findByText('Tese de IRR da segunda página.')).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Tema 45 — TST (IRR)' })).toBeInTheDocument()
    expect(screen.getByText('Página 2 de 3')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Anterior' }))
    expect(await screen.findByText('Enunciado da súmula vinculante quatorze.')).toBeInTheDocument()
    expect(screen.getByText('Página 1 de 3')).toBeInTheDocument()
  })
})

describe('vitrine de flashcards', () => {
  const cards = [
    item({ id: 101, numeroTema: '11', enunciado: 'Texto do primeiro card.' }),
    item({ id: 102, numeroTema: '12', enunciado: 'Texto do segundo card.' }),
  ]

  it('abre o estudo ao clicar, testa a memória, passa ao próximo e volta', async () => {
    vitrine = cards
    const user = userEvent.setup()
    montar()

    await user.click(await screen.findByRole('button', { name: /Súmula 11 — STF/ }))
    expect(screen.getByRole('heading', { level: 1, name: 'Súmula 11 — STF' })).toHaveFocus()

    await user.click(screen.getByRole('button', { name: 'Testar a memória' }))
    expect(screen.getByText(/O que diz este enunciado/)).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Próximo card' }))
    expect(screen.getByRole('heading', { level: 1, name: 'Súmula 12 — STF' })).toBeInTheDocument()
    expect(screen.getByText(/O que diz este enunciado/)).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Voltar aos cards' }))
    await waitFor(() =>
      expect(screen.queryByRole('button', { name: 'Voltar aos cards' })).not.toBeInTheDocument(),
    )
    expect(screen.getByRole('button', { name: /Súmula 11 — STF/ })).toBeVisible()
  })

  it('avança sozinha e para quando pausada', async () => {
    vitrine = cards
    const rolar = vi.fn()
    Element.prototype.scrollTo = rolar
    vi.useFakeTimers({ shouldAdvanceTime: true })
    const user = userEvent.setup({ advanceTimers: vi.advanceTimersByTime })
    montar()
    await screen.findByRole('button', { name: /Súmula 11 — STF/ })

    rolar.mockClear()
    await act(() => vi.advanceTimersByTimeAsync(INTERVALO_VITRINE))
    expect(rolar).toHaveBeenCalledWith({ left: 0, behavior: 'smooth' })

    await user.click(screen.getByRole('button', { name: 'Pausar a vitrine' }))
    rolar.mockClear()
    await act(() => vi.advanceTimersByTimeAsync(INTERVALO_VITRINE * 3))
    expect(rolar).not.toHaveBeenCalled()
    Reflect.deleteProperty(Element.prototype, 'scrollTo')
  })
})

describe('rótulos da jurisprudência', () => {
  it('formata as referências conhecidas e mantém o tipo desconhecido', () => {
    expect(referenciaJurisprudencia(item({ id: 1, tipo: 'tese_repercussao_geral', numeroTema: '999' })))
      .toBe('Tema 999 — STF (repercussão geral)')
    expect(referenciaJurisprudencia(item({ id: 2, tipo: 'outro_tipo', numeroTema: '7' })))
      .toBe('outro_tipo 7 — STF')
    expect(referenciaJurisprudencia(item({ id: 3, numeroTema: null }))).toBe('Súmula — STF')
  })

  it('mapeia a situação sem inventar: desconhecida aparece como veio', () => {
    expect(rotuloSituacao('vigente')?.rotulo).toBe('Vigente')
    expect(rotuloSituacao('pendente_questao_juridica')?.rotulo).toBe('Pendente')
    expect(rotuloSituacao('tese_superada')?.tom).toBe('negativo')
    expect(rotuloSituacao('Há; Cancelado')?.rotulo).toBe('Cancelado')
    expect(rotuloSituacao('Não há (questão infraconstitucional); Trânsito em Julgado')?.rotulo)
      .toBe('Sem repercussão geral')
    expect(rotuloSituacao('Há; Trânsito em Julgado')?.rotulo).toBe('Com repercussão geral')
    expect(rotuloSituacao('em análise pelo plenário')?.rotulo).toBe('em análise pelo plenário')
    expect(rotuloSituacao(null)).toBeNull()
  })
})
