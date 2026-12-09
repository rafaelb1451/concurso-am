import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import Auth from './Auth'
import { jsonResponse, mockFetch } from './test/fixtures'

afterEach(() => {
  vi.unstubAllGlobals()
  localStorage.clear()
  window.history.replaceState({}, '', '/')
})

describe('Auth', () => {
  it('exige termos e privacidade no cadastro', async () => {
    const user = userEvent.setup()
    mockFetch(() => jsonResponse({
      token: null,
      usuario: { id: 1, nome: 'Aluno', email: 'aluno@qb.local', admin: false, emailVerificado: false },
    }))
    render(<Auth onAutenticado={() => {}} />)

    await user.click(screen.getByRole('button', { name: 'Criar conta grátis' }))
    await user.type(screen.getByPlaceholderText('Seu nome'), 'Aluno')
    await user.type(screen.getByPlaceholderText('voce@email.com'), 'aluno@qb.local')
    await user.type(screen.getByPlaceholderText(/Mínimo 10 caracteres/), 'Test123456')

    const criar = screen.getByRole('button', { name: 'Criar minha conta' })
    expect(criar).toBeDisabled()

    expect(screen.getByRole('link', { name: 'termos de uso' })).toHaveAttribute('href', '/termos.html')
    expect(screen.getByRole('link', { name: 'Política de Privacidade' })).toHaveAttribute('href', '/privacidade.html')
    await user.click(screen.getByRole('checkbox', { name: /aceito os termos/ }))
    await user.click(screen.getByRole('checkbox', { name: /tratamento dos meus dados/ }))
    expect(criar).toBeEnabled()

    await user.click(criar)
    expect(await screen.findByText(/Confira seu e-mail/)).toBeInTheDocument()
  })

  it('abre direto no cadastro para quem clicou em criar conta', () => {
    mockFetch(() => jsonResponse({}))
    render(<Auth modoInicial="cadastro" onAutenticado={() => {}} />)

    expect(screen.getByPlaceholderText('Seu nome')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Criar minha conta' })).toBeInTheDocument()
  })

  it('volta ao site pelo botão de voltar em tela cheia', async () => {
    const user = userEvent.setup()
    const onVoltar = vi.fn()
    render(<Auth onAutenticado={() => {}} onVoltar={onVoltar} />)

    await user.click(screen.getByRole('button', { name: 'Voltar ao site' }))
    expect(onVoltar).toHaveBeenCalledTimes(1)
  })

  it('envia solicitação de recuperação sem revelar se o e-mail existe', async () => {
    const user = userEvent.setup()
    mockFetch(() => jsonResponse({ ok: true }))
    render(<Auth onAutenticado={() => {}} />)

    await user.click(screen.getByRole('button', { name: 'Esqueci minha senha' }))
    await user.type(screen.getByPlaceholderText('voce@email.com'), 'desconhecido@qb.local')
    await user.click(screen.getByRole('button', { name: 'Enviar link de recuperação' }))

    expect(await screen.findByText(/Se o e-mail estiver cadastrado/)).toBeInTheDocument()
  })
})
