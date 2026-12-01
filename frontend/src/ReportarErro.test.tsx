import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import ReportarErro from './ReportarErro'
import { jsonResponse, mockFetch } from './test/fixtures'

describe('ReportarErro', () => {
  it('exige descrição em "Outro" e envia o reporte da questão', async () => {
    const user = userEvent.setup()
    const fetchMock = mockFetch((url) => {
      if (url === '/api/questoes/42/reportar') return jsonResponse({ ok: true })
      throw new Error(`rota não mockada: ${url}`)
    })
    render(<ReportarErro questaoId={42} />)

    await user.click(screen.getByRole('button', { name: /Reportar erro/ }))
    await user.selectOptions(screen.getByLabelText('O que está errado?'), 'OUTRO')
    await user.click(screen.getByRole('button', { name: 'Enviar reporte' }))
    expect(screen.getByRole('alert')).toHaveTextContent('Descreva o problema')
    expect(fetchMock).not.toHaveBeenCalled()

    await user.type(screen.getByRole('textbox'), 'Alternativa B repetida')
    await user.click(screen.getByRole('button', { name: 'Enviar reporte' }))

    expect(await screen.findByRole('status')).toHaveTextContent('Recebemos o seu reporte')
    const [, init] = fetchMock.mock.calls[0]
    expect(JSON.parse(String(init?.body))).toEqual({ motivo: 'OUTRO', descricao: 'Alternativa B repetida' })
  })
})
