import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import Admin from './Admin'
import type { AdminUsuario } from './api'
import { concursos, jsonResponse, mockFetch } from './test/fixtures'

const base = { admin: false, criadaEm: '2026-11-20T10:00:00Z', periodoFim: null, certames: [] as string[] }
const usuarios: AdminUsuario[] = [
  {
    ...base, id: 1, nome: 'Rafael Admin', email: 'admin@exemplo.com', admin: true, plano: 'PLUS',
    statusAssinatura: 'ATIVA', liberaPro: true, periodoFim: '2027-11-27T00:00:00Z',
    certames: ['ALEPA', 'CREA-AM', 'DPE-AM', 'PC-AM', 'PM-AM'],
  },
  { ...base, id: 2, nome: 'Lia Beatrice', email: 'lia@exemplo.com', plano: 'FREE', statusAssinatura: 'PENDENTE', liberaPro: false },
  { ...base, id: 3, nome: 'David', email: 'david@exemplo.com', plano: 'FREE', statusAssinatura: 'SEM_ASSINATURA', liberaPro: false },
]

beforeEach(() => {
  localStorage.setItem('qb_token', 'token-teste')
  mockFetch((url) => {
    if (url.startsWith('/api/admin/usuarios')) return jsonResponse(usuarios)
    if (url === '/api/planos') {
      return jsonResponse([
        { id: 2, codigo: 'BASICO', nome: 'Básico', valorCentavos: 2990, pago: true },
        { id: 3, codigo: 'PLUS', nome: 'Plus', valorCentavos: 5990, pago: true },
      ])
    }
    if (url === '/api/concursos?catalogo=true') return jsonResponse(concursos)
    throw new Error(`rota não mockada: ${url}`)
  })
})

afterEach(() => {
  vi.unstubAllGlobals()
  localStorage.clear()
})

describe('Admin — alunos', () => {
  it('resume a base, resume os certames e só oferece revogar a quem tem acesso', async () => {
    render(<Admin />)

    expect(await screen.findByText('Rafael Admin')).toBeInTheDocument()
    expect(screen.getByText('PLUS · ativo')).toBeInTheDocument()
    expect(screen.getByText('FREE · checkout pendente')).toBeInTheDocument()
    // 5 certames: mostra 3 e um "+2"
    expect(screen.getByRole('button', { name: 'Ver os 5 certames de Rafael Admin' })).toHaveTextContent('+2')
    expect(screen.getAllByRole('button', { name: /^Revogar acesso de/ })).toHaveLength(1)
  })

  it('filtra por situação e prepara a concessão com o e-mail', async () => {
    const user = userEvent.setup()
    window.scrollTo = vi.fn()
    render(<Admin />)
    await screen.findByText('Rafael Admin')

    await user.click(screen.getByRole('button', { name: /Pendentes/ }))
    expect(screen.getByText('Lia Beatrice')).toBeInTheDocument()
    expect(screen.queryByText('David')).not.toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Conceder acesso a Lia Beatrice' }))
    expect(screen.getByLabelText('E-mail do aluno')).toHaveValue('lia@exemplo.com')
  })
})

describe('Admin — funil', () => {
  it('abre o funil sob demanda e mostra etapas com conversão', async () => {
    mockFetch((url) => {
      if (url.startsWith('/api/admin/usuarios')) return jsonResponse(usuarios)
      if (url === '/api/planos') return jsonResponse([])
      if (url === '/api/concursos?catalogo=true') return jsonResponse(concursos)
      if (url === '/api/admin/funil?dias=30') {
        return jsonResponse({
          dias: 30,
          etapas: [
            { chave: 'visita', rotulo: 'Visitantes', total: 200 },
            { chave: 'pratica_iniciada', rotulo: 'Começaram a prática grátis', total: 50 },
            { chave: 'pagamento', rotulo: 'Pagaram', total: 2 },
          ],
          origens: [{ origem: 'google.com', visitantes: 120 }],
        })
      }
      throw new Error(`rota não mockada: ${url}`)
    })
    render(<Admin />)
    await userEvent.click(await screen.findByRole('button', { name: 'Ver funil' }))
    expect(await screen.findByText('Visitantes')).toBeInTheDocument()
    expect(screen.getByText(/25% da etapa anterior/)).toBeInTheDocument()
    expect(screen.getByText(/4,0% da etapa anterior · 1,0% do total/)).toBeInTheDocument()
    expect(screen.getByText('google.com')).toBeInTheDocument()
  })
})
