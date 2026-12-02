import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import type { EditalDetalhe, EditalResumo, HojeEstudo, PlanoEstudo } from '../api'
import { jsonResponse, mockFetch } from '../test/fixtures'
import Editais from './Editais'
import Hoje from './Hoje'

afterEach(() => {
  vi.unstubAllGlobals()
})

const resumo: EditalResumo = {
  certame: 'PC-AM',
  titulo: 'Polícia Civil do Amazonas — Investigador',
  orgao: 'Polícia Civil do Amazonas',
  cargo: 'Investigador, Escrivão e Delegado',
  banca: 'FGV',
  area: 'POLICIAL',
  escolaridade: 'SUPERIOR',
  uf: 'AM',
  situacao: 'ABERTO',
  inscricoesInicio: '2026-11-01',
  inscricoesFim: '2026-12-20',
  dataProva: null,
  vagas: 300,
  remuneracao: null,
  linkOficial: null,
  materias: 2,
  topicos: 3,
  diasParaFimInscricao: 5,
}

const detalhe: EditalDetalhe = {
  edital: resumo,
  totalTopicos: 2,
  estudados: 0,
  percentual: 0,
  planoAtivo: false,
  materias: [
    {
      materia: 'Direito Penal',
      peso: 3,
      totalTopicos: 2,
      estudados: 0,
      percentual: 0,
      materiais: [],
      topicos: [
        {
          chave: 'direito-penal/crimes-contra-a-vida',
          paiChave: null,
          nome: 'Crimes contra a vida',
          assunto: 'Crimes contra a vida',
          ordem: 1,
          questoes: 40,
          status: 'NAO_INICIADO',
          estudadoEm: null,
          respondidas: null,
          acertos: null,
          materiais: [],
          proximaRevisao: null,
        },
        {
          chave: 'direito-penal/teoria-do-crime',
          paiChave: null,
          nome: 'Teoria do crime',
          assunto: 'Teoria do crime',
          ordem: 2,
          questoes: 30,
          status: 'ESTUDANDO',
          estudadoEm: null,
          respondidas: 10,
          acertos: 7,
          materiais: [],
          proximaRevisao: null,
        },
      ],
    },
  ],
}

const plano: PlanoEstudo = {
  certame: 'PC-AM',
  tituloEdital: resumo.titulo,
  modo: 'SEMANAL',
  minutosSemana: [60, 60, 60, 60, 60, 0, 0],
  blocoMinutos: 60,
  dificuldades: { 'Direito Penal': 3 },
  lembreteEmail: false,
  minutosSemanais: 300,
  ciclo: [],
  cicloPosicao: 0,
}

describe('Editais', () => {
  it('lista os editais e abre o verticalizado; o marcador avança o status do tópico', async () => {
    const user = userEvent.setup()
    const fetchMock = mockFetch((url, init) => {
      if (url.startsWith('/api/publico/editais')) return jsonResponse([resumo])
      if (url === '/api/editais/PC-AM') return jsonResponse(detalhe)
      if (url === '/api/plano-estudo') return jsonResponse({ plano: null })
      if (url === '/api/editais/PC-AM/progresso' && init?.method === 'POST') {
        return jsonResponse({ chave: 'direito-penal/teoria-do-crime', status: 'ESTUDADO', estudadoEm: '2026-12-15', revisoesAgendadas: 3 })
      }
      throw new Error(`rota não mockada: ${url}`)
    })
    const praticar = vi.fn()
    render(<Editais onPraticar={praticar} onPlanoSalvo={() => undefined} />)

    expect(await screen.findByText('Inscrições abertas · faltam 5 dias')).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: /Polícia Civil do Amazonas/ }))

    expect(await screen.findByText('Crimes contra a vida')).toBeInTheDocument()
    expect(screen.getByText('Você: 7/10 (70%)')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: /Teoria do crime: Estudando/ }))
    expect(await screen.findByText(/Revisões agendadas/)).toBeInTheDocument()
    const corpo = JSON.parse(String(fetchMock.mock.calls.find((c) => String(c[0]).endsWith('/progresso'))?.[1]?.body))
    expect(corpo).toEqual({ chave: 'direito-penal/teoria-do-crime', status: 'ESTUDADO' })

    await user.click(screen.getAllByRole('button', { name: 'Praticar questões' })[0])
    expect(praticar).toHaveBeenCalledWith('PC-AM', 'Direito Penal', 'Crimes contra a vida')
  })

  it('monta o plano com os minutos de cada dia', async () => {
    const user = userEvent.setup()
    const fetchMock = mockFetch((url, init) => {
      if (url === '/api/editais/PC-AM') return jsonResponse(detalhe)
      if (url === '/api/plano-estudo' && init?.method === 'PUT') return jsonResponse(plano)
      if (url === '/api/plano-estudo') return jsonResponse({ plano: null })
      throw new Error(`rota não mockada: ${url}`)
    })
    const salvo = vi.fn()
    render(<Editais certameInicial="PC-AM" onPraticar={() => undefined} onPlanoSalvo={salvo} />)

    await user.click(await screen.findByRole('button', { name: 'Montar meu cronograma' }))
    await user.click(screen.getByRole('radio', { name: /Ciclo de estudos/ }))
    await user.click(screen.getByRole('button', { name: 'Gerar meu cronograma' }))

    await waitFor(() => expect(salvo).toHaveBeenCalled())
    const put = fetchMock.mock.calls.find((c) => c[1]?.method === 'PUT')
    const corpo = JSON.parse(String(put?.[1]?.body))
    expect(corpo.certame).toBe('PC-AM')
    expect(corpo.modo).toBe('CICLO')
    expect(corpo.minutosSemana).toHaveLength(7)
    expect(corpo.dificuldades).toEqual({ 'Direito Penal': 2 })
  })
})

describe('Hoje', () => {
  it('sem plano, convida a escolher o edital', async () => {
    const user = userEvent.setup()
    mockFetch((url) => {
      if (url === '/api/plano-estudo/hoje') return jsonResponse({ message: 'Você ainda não montou um plano de estudos.' }, false, 404)
      throw new Error(`rota não mockada: ${url}`)
    })
    const irEditais = vi.fn()
    render(<Hoje onIrEditais={irEditais} onPraticar={() => undefined} />)
    await user.click(await screen.findByRole('button', { name: 'Escolher meu edital' }))
    expect(irEditais).toHaveBeenCalled()
  })

  it('mostra as tarefas do dia e conclui a teoria e a revisão', async () => {
    const user = userEvent.setup()
    const hoje: HojeEstudo = {
      plano,
      data: '2026-12-14',
      minutosDisponiveis: 120,
      minutosFeitos: 0,
      revisoesAtrasadas: 1,
      proximosDias: [{ data: '2026-12-15', minutosDisponiveis: 60, minutosPlanejados: 60, tarefas: [] }],
      tarefas: [
        { id: 'R:9', tipo: 'REVISAO', materia: 'Direito Penal', chave: 'direito-penal/x', assunto: 'X', titulo: 'Revisão de 7 dias: X', minutos: 15, questoes: 0, revisaoId: 9, concluida: false },
        { id: 'T:direito-penal/y', tipo: 'TEORIA', materia: 'Direito Penal', chave: 'direito-penal/y', assunto: 'Y', titulo: 'Y', minutos: 36, questoes: 0, revisaoId: null, concluida: false },
        { id: 'Q:direito-penal/y', tipo: 'QUESTOES', materia: 'Direito Penal', chave: 'direito-penal/y', assunto: 'Y', titulo: '8 questões: Y', minutos: 24, questoes: 8, revisaoId: null, concluida: false },
      ],
    }
    const chamadas: string[] = []
    mockFetch((url, init) => {
      if (init?.method === 'POST') chamadas.push(url)
      if (url === '/api/plano-estudo/hoje') return jsonResponse(hoje)
      if (url.startsWith('/api/plano-estudo/estatisticas')) {
        return jsonResponse({
          certame: 'PC-AM', totalTopicos: 2, estudados: 1, percentual: 50, materias: [], fortes: [], fracos: [],
          sequenciaDias: 2, melhorSequencia: 4, minutosTotais: 90, minutosSemana: 60, metaSemanalMinutos: 300,
          minutosPorTipo: {}, ultimos28Dias: [], revisoesFeitas: 1, revisoesPendentes: 1,
        })
      }
      if (init?.method === 'POST') return jsonResponse({ ok: true })
      throw new Error(`rota não mockada: ${url}`)
    })
    const praticar = vi.fn()
    render(<Hoje onIrEditais={() => undefined} onPraticar={praticar} />)

    expect(await screen.findByText('Revisão de 7 dias: X')).toBeInTheDocument()
    expect(screen.getByText(/1 revisão atrasada/)).toBeInTheDocument()
    expect(await screen.findByText('50%')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Fazer 8 questões' }))
    expect(praticar).toHaveBeenCalledWith('PC-AM', 'Direito Penal', 'Y')

    const concluir = screen.getAllByRole('button', { name: 'Concluir' })
    await user.click(concluir[0])
    await user.click(concluir[1])
    await waitFor(() =>
      expect(chamadas).toEqual(['/api/revisoes/9/concluir', '/api/plano-estudo/topicos/concluir']),
    )
  })
})
