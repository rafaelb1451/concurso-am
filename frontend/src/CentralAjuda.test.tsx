import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import CentralAjuda, { filtrarPerguntas } from './CentralAjuda'
import { jsonResponse, mockFetch } from './test/fixtures'

describe('filtrarPerguntas', () => {
  it('ignora acento e maiúscula e exige todos os termos', () => {
    expect(filtrarPerguntas('EXCLUO conta').map((p) => p.pergunta)).toContain(
      'Como excluo minha conta ou baixo meus dados (LGPD)?',
    )
    expect(filtrarPerguntas('pix').length).toBeGreaterThan(0)
    expect(filtrarPerguntas('xyzabc')).toHaveLength(0)
  })
})

describe('CentralAjuda', () => {
  it('abre pelo botão flutuante, busca nas dúvidas e fecha com Esc devolvendo o foco', async () => {
    const user = userEvent.setup()
    mockFetch(() => jsonResponse({ envioDisponivel: true, email: 'suporte@qb.test' }))
    render(<CentralAjuda />)

    const botao = screen.getByRole('button', { name: 'Ajuda' })
    await user.click(botao)
    expect(screen.getByRole('dialog', { name: 'Central de ajuda' })).toBeInTheDocument()

    await user.type(screen.getByLabelText('Buscar nas dúvidas'), 'limite gratuito')
    expect(screen.getByText('Qual é o limite do plano gratuito?')).toBeInTheDocument()
    expect(screen.queryByText('Como funciona o Simulado?')).not.toBeInTheDocument()

    await user.keyboard('{Escape}')
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    await waitFor(() => expect(botao).toHaveFocus())
  })

  it('aluno logado envia com o e-mail pré-preenchido', async () => {
    const user = userEvent.setup()
    const fetchMock = mockFetch((url) => {
      if (url === '/api/publico/suporte') return jsonResponse({ envioDisponivel: true, email: 'suporte@qb.test' })
      if (url === '/api/publico/suporte/contato') return jsonResponse({ ok: true })
      throw new Error(`rota não mockada: ${url}`)
    })
    render(<CentralAjuda usuario={{ nome: 'Ana', email: 'ana@qb.test' }} acimaDaNavInferior />)

    await user.click(screen.getByRole('button', { name: 'Ajuda' }))
    await user.click(screen.getByRole('tab', { name: 'Falar com o suporte' }))
    expect(screen.getByLabelText('Seu e-mail')).toHaveValue('ana@qb.test')

    await user.click(screen.getByRole('button', { name: 'Enviar mensagem' }))
    expect(screen.getByRole('alert')).toHaveTextContent('assunto')

    await user.type(screen.getByLabelText('Assunto'), 'Pagamento')
    await user.type(screen.getByLabelText('Mensagem'), 'Paguei o Pix e o plano não mudou.')
    await user.click(screen.getByRole('button', { name: 'Enviar mensagem' }))

    expect(await screen.findByRole('status')).toHaveTextContent('Mensagem enviada')
    const chamada = fetchMock.mock.calls.find(([url]) => url === '/api/publico/suporte/contato')
    expect(JSON.parse(String(chamada?.[1]?.body))).toEqual({
      nome: 'Ana',
      email: 'ana@qb.test',
      assunto: 'Pagamento',
      mensagem: 'Paguei o Pix e o plano não mudou.',
      site: '',
    })
  })

  it('sem SMTP oferece o mailto e desabilita o envio', async () => {
    const user = userEvent.setup()
    mockFetch(() => jsonResponse({ envioDisponivel: false, email: 'suporte@qb.test' }))
    render(<CentralAjuda />)

    await user.click(screen.getByRole('button', { name: 'Ajuda' }))
    await user.click(screen.getByRole('tab', { name: 'Falar com o suporte' }))

    const link = await screen.findByRole('link', { name: 'suporte@qb.test' })
    expect(link.getAttribute('href')).toMatch(/^mailto:suporte@qb\.test\?subject=/)
    expect(screen.getByRole('button', { name: 'Enviar mensagem' })).toBeDisabled()
  })
})
