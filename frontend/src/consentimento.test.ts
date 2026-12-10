import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { beforeEach, describe, expect, it, vi } from 'vitest'

/** O script é embutido pelo backend nas páginas de conteúdo (Anuncios.java); aqui roda no jsdom. */
const codigo = readFileSync(
  resolve(__dirname, '../../backend/src/main/resources/publicidade/consentimento.js'),
  'utf8',
)

function abrirPagina() {
  document.documentElement.className = ''
  document.head.innerHTML = ''
  document.body.innerHTML = `
    <ins class="adsbygoogle"></ins>
    <button data-consentimento="abrir">Preferências</button>
    <section id="consentimento" tabindex="-1" hidden>
      <button data-consentimento="rejeitar">Rejeitar</button>
      <button data-consentimento="aceitar">Aceitar</button>
    </section>`
  delete (window as { adsbygoogle?: unknown }).adsbygoogle
  const s = document.createElement('script')
  s.setAttribute('data-cliente', 'ca-pub-0000000000000000')
  vi.spyOn(document, 'currentScript', 'get').mockReturnValue(s)
  new Function(codigo)()
}

const doGoogle = () => document.querySelectorAll('script[src*="googlesyndication"]').length
const aviso = () => document.getElementById('consentimento')!
const clicar = (acao: string) =>
  document.querySelector<HTMLButtonElement>(`[data-consentimento="${acao}"]`)!.click()

describe('consentimento de publicidade', () => {
  beforeEach(() => {
    localStorage.clear()
    Object.defineProperty(navigator, 'globalPrivacyControl', { value: undefined, configurable: true })
  })

  it('não carrega nada do Google antes da escolha', () => {
    abrirPagina()
    expect(aviso().hidden).toBe(false)
    expect(doGoogle()).toBe(0)
  })

  it('carrega uma vez depois de aceitar e lembra na próxima página', () => {
    abrirPagina()
    clicar('aceitar')
    expect(aviso().hidden).toBe(true)
    expect(doGoogle()).toBe(1)
    abrirPagina()
    expect(aviso().hidden).toBe(true)
    expect(doGoogle()).toBe(1)
  })

  it('rejeitar mantém bloqueado, sem perguntar de novo, e dá para reabrir', () => {
    abrirPagina()
    clicar('rejeitar')
    abrirPagina()
    expect(aviso().hidden).toBe(true)
    expect(doGoogle()).toBe(0)
    clicar('abrir')
    expect(aviso().hidden).toBe(false)
  })

  it('escolha vencida pergunta de novo', () => {
    const velha = Date.now() - 181 * 24 * 60 * 60 * 1000
    localStorage.setItem('qb_consentimento', JSON.stringify({ versao: 1, anuncios: true, em: velha }))
    abrirPagina()
    expect(aviso().hidden).toBe(false)
    expect(doGoogle()).toBe(0)
  })

  it('GPC vale como recusa', () => {
    Object.defineProperty(navigator, 'globalPrivacyControl', { value: true, configurable: true })
    abrirPagina()
    expect(aviso().hidden).toBe(true)
    expect(doGoogle()).toBe(0)
  })
})
