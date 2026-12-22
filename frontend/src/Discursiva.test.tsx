import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import type { DiscursivaAcesso, DiscursivaResposta, DiscursivaTemaResumo } from './api'
import Discursiva from './Discursiva'
import { jsonResponse, mockFetch } from './test/fixtures'

afterEach(() => vi.unstubAllGlobals())

const acessoFree: DiscursivaAcesso = {
  plano: 'FREE', limiteSemanal: 2, enviadasSemana: 1, restantesSemana: 1,
  correcaoIa: false, caracteresPorLinha: 90, maxCaracteres: 6000,
}

const tema: DiscursivaTemaResumo = {
  id: 7, codigo: 'anpd-x', certame: 'ANPD', tipo: 'REDACAO', formacao: null, materia: 'Redação',
  assunto: 'Dados', titulo: 'Tema de teste', limiteLinhas: 20, linhasMinimas: null, pontuacaoMaxima: 20,
  tentativas: 0, melhorNota: null, temRascunho: false,
}

const enviada: DiscursivaResposta = {
  resumo: {
    id: 11, temaId: 7, temaTitulo: 'Tema de teste', certame: 'ANPD', tipo: 'REDACAO', status: 'ENVIADA',
    linhas: 1, caracteres: 30, palavras: 5, tempoSegundos: 0, criadaEm: '2026-12-21T10:00:00Z',
    enviadaEm: '2026-12-21T10:00:00Z', notaTotal: null, pontuacaoMaxima: 20,
  },
  texto: 'Texto enviado pelo aluno em teste.',
  limiteLinhas: 20,
  linhasMinimas: null,
  notas: [],
  correcaoIa: null,
  correcaoIaEm: null,
  espelho: {
    criterios: [
      { id: 1, ordem: 1, nome: 'Domínio do tema', descricao: 'Desc 1', pontosMax: 12 },
      { id: 2, ordem: 2, nome: 'Estrutura', descricao: 'Desc 2', pontosMax: 8 },
    ],
    respostaModelo: 'Modelo de resposta.',
    errosComuns: ['Erro comum um'],
    fundamento: 'LGPD, art. 1º',
  },
}

function montar(acesso = acessoFree) {
  const chamadas: { url: string; metodo: string }[] = []
  mockFetch((url, init) => {
    chamadas.push({ url, metodo: init?.method ?? 'GET' })
    if (url === '/api/discursiva/acesso') return jsonResponse(acesso)
    if (url === '/api/discursiva/certames')
      return jsonResponse([{ certame: 'ANPD', temas: 1, redacoes: 1, situacoes: 0, liberado: true }])
    if (url.startsWith('/api/discursiva/temas?')) return jsonResponse([tema])
    if (url === '/api/discursiva/temas/7')
      return jsonResponse({ tema, enunciado: 'Enunciado do tema de teste.', rascunho: null })
    if (url === '/api/discursiva/temas/7/respostas') return jsonResponse(enviada)
    if (url === '/api/discursiva/respostas/11') return jsonResponse(enviada)
    if (url === '/api/discursiva/respostas/11/autoavaliacao')
      return jsonResponse({ ...enviada, notas: [{ criterioId: 1, nota: 10 }, { criterioId: 2, nota: 6 }] })
    return jsonResponse({ message: 'não mockado' }, false)
  })
  return chamadas
}

describe('Discursiva', () => {
  it('mostra o limite semanal do plano gratuito e os temas do certame', async () => {
    montar()
    render(<Discursiva />)
    expect(await screen.findByText('Tema de teste')).toBeInTheDocument()
    expect(screen.getByText(/1 de 2 envios restantes nesta semana/)).toBeInTheDocument()
  })

  it('conta linhas enquanto escreve, envia e mostra o espelho com autoavaliação', async () => {
    const chamadas = montar()
    const user = userEvent.setup()
    render(<Discursiva />)
    await user.click(await screen.findByRole('button', { name: /Escrever/ }))
    expect(await screen.findByText('Enunciado do tema de teste.')).toBeInTheDocument()

    const campo = screen.getByLabelText('Seu texto')
    expect(screen.getByText(/0 de 20 linhas/)).toBeInTheDocument()
    await user.type(campo, 'Texto de teste com mais de vinte caracteres.')
    expect(screen.getByText(/1 de 20 linhas/)).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: /Enviar e ver o espelho/ }))
    expect(await screen.findByText('Modelo de resposta.')).toBeInTheDocument()
    expect(screen.getByText('Erro comum um')).toBeInTheDocument()
    expect(screen.getByText('Total: 0/20')).toBeInTheDocument()
    expect(chamadas.some((c) => c.url === '/api/discursiva/temas/7/respostas' && c.metodo === 'POST')).toBe(true)

    // sem Plus: oferece o upgrade, sem botão de IA
    expect(screen.getByText(/faz parte do plano Plus/)).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Corrigir com IA/ })).toBeNull()

    const salvar = screen.getByRole('button', { name: 'Salvar autoavaliação' })
    expect(salvar).toBeDisabled()
    await user.type(screen.getByLabelText(/Nota em Domínio do tema/), '10')
    await user.type(screen.getByLabelText(/Nota em Estrutura/), '6')
    expect(screen.getByText('Total: 16/20')).toBeInTheDocument()
    await user.click(salvar)
    expect(await screen.findByText('Autoavaliação salva.')).toBeInTheDocument()
  })

  it('bloqueia nota acima do peso do critério', async () => {
    montar()
    const user = userEvent.setup()
    render(<Discursiva />)
    await user.click(await screen.findByRole('button', { name: /Escrever/ }))
    await user.type(await screen.findByLabelText('Seu texto'), 'Texto de teste com mais de vinte caracteres.')
    await user.click(screen.getByRole('button', { name: /Enviar e ver o espelho/ }))
    await user.type(await screen.findByLabelText(/Nota em Domínio do tema/), '13')
    await user.type(screen.getByLabelText(/Nota em Estrutura/), '1')
    expect(screen.getByRole('alert')).toHaveTextContent(/notas inteiras/)
    expect(screen.getByRole('button', { name: 'Salvar autoavaliação' })).toBeDisabled()
  })

  it('no Plus oferece a correção por IA com aviso de privacidade', async () => {
    montar({ ...acessoFree, plano: 'PLUS', limiteSemanal: null, restantesSemana: null, correcaoIa: true })
    const user = userEvent.setup()
    render(<Discursiva />)
    await user.click(await screen.findByRole('button', { name: /Escrever/ }))
    await user.type(await screen.findByLabelText('Seu texto'), 'Texto de teste com mais de vinte caracteres.')
    await user.click(screen.getByRole('button', { name: /Enviar e ver o espelho/ }))
    await waitFor(() => expect(screen.getByRole('button', { name: 'Corrigir com IA' })).toBeInTheDocument())
    expect(screen.getByText(/enviado ao provedor do Tutor de IA/)).toBeInTheDocument()
  })
})
