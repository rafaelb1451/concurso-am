import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import AvisoCookies from './AvisoCookies'
import Novidades from './Novidades'
import { NOVIDADES, CHAVE_NOVIDADES, visitouAntes } from './novidades'
import { CHAVE_CONSENTIMENTO, lerConsentimento } from './consentimento'
import type { Usuario } from './api'

const usuario = { id: 1, nome: 'Ana', email: 'a@b.c' } as unknown as Usuario

describe('AvisoCookies', () => {
  beforeEach(() => localStorage.clear())

  it('aparece sem escolha e grava o aceite no formato compartilhado', async () => {
    render(<AvisoCookies />)
    expect(screen.getByRole('dialog', { name: /privacidade/i })).toBeTruthy()
    await userEvent.click(screen.getByRole('button', { name: 'Aceitar' }))
    expect(screen.queryByRole('dialog')).toBeNull()
    const c = JSON.parse(localStorage.getItem(CHAVE_CONSENTIMENTO)!)
    expect(c).toMatchObject({ versao: 2, anuncios: true })
    expect(lerConsentimento()).toBe(true)
  })

  it('"Só o necessário" grava recusa', async () => {
    render(<AvisoCookies />)
    await userEvent.click(screen.getByRole('button', { name: 'Só o necessário' }))
    expect(lerConsentimento()).toBe(false)
  })

  it('não aparece se já respondeu', () => {
    localStorage.setItem(CHAVE_CONSENTIMENTO, JSON.stringify({ versao: 2, anuncios: false, em: Date.now() }))
    render(<AvisoCookies />)
    expect(screen.queryByRole('dialog')).toBeNull()
  })
})

describe('Novidades', () => {
  beforeEach(() => localStorage.clear())
  const responder = () =>
    localStorage.setItem(CHAVE_CONSENTIMENTO, JSON.stringify({ versao: 2, anuncios: false, em: Date.now() }))

  it('espera o aviso de cookies e o login', () => {
    const { rerender } = render(<Novidades usuario={usuario} />)
    expect(screen.queryByText('O que mudou')).toBeNull()
    responder()
    rerender(<Novidades usuario={null} />)
    expect(screen.queryByText('O que mudou')).toBeNull()
  })

  it('mostra uma vez e lembra', async () => {
    responder()
    const { unmount } = render(<Novidades usuario={usuario} />)
    expect(screen.getByText('O que mudou')).toBeTruthy()
    await userEvent.click(screen.getByRole('button', { name: 'Entendi' }))
    expect(localStorage.getItem(CHAVE_NOVIDADES)).toBe(NOVIDADES.id)
    unmount()
    render(<Novidades usuario={usuario} />)
    expect(screen.queryByText('O que mudou')).toBeNull()
  })

  it('visitante que volta vê o popup e pode ir para o login', async () => {
    responder()
    const entrar = vi.fn()
    render(<Novidades usuario={null} voltando onEntrar={entrar} />)
    await userEvent.click(screen.getByRole('button', { name: 'Entrar para comentar' }))
    expect(entrar).toHaveBeenCalled()
    expect(localStorage.getItem(CHAVE_NOVIDADES)).toBe(NOVIDADES.id)
    expect(screen.queryByText('O que mudou')).toBeNull()
  })

  it('reconhece quem já esteve no site, não quem chegou agora', () => {
    expect(visitouAntes()).toBe(false)
    responder() // respondeu o aviso nesta mesma versão
    expect(visitouAntes()).toBe(false)
    localStorage.setItem(CHAVE_CONSENTIMENTO, JSON.stringify({ versao: 1, anuncios: true, em: Date.now() }))
    expect(visitouAntes()).toBe(true)
    localStorage.clear()
    localStorage.setItem(CHAVE_NOVIDADES, '2026-12-12')
    expect(visitouAntes()).toBe(true)
  })
})
