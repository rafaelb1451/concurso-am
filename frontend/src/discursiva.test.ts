import { describe, expect, it } from 'vitest'
import { contarTexto, formatarTempo } from './discursiva'

describe('contarTexto', () => {
  it('texto vazio não tem linhas', () => {
    expect(contarTexto('  \n\n ')).toEqual({ linhas: 0, caracteres: 0, palavras: 0 })
  })
  it('cada parágrafo ocupa linhas inteiras e parágrafo vazio não conta', () => {
    const c = contarTexto(`${'a'.repeat(100)}\n\nUm parágrafo curto.\r\n${'b'.repeat(90)}`)
    expect(c.linhas).toBe(4)
    expect(c.palavras).toBe(5)
  })
  it('conta palavras e caracteres como o servidor', () => {
    expect(contarTexto('Proteção de dados pessoais')).toEqual({ linhas: 1, caracteres: 26, palavras: 4 })
  })
})

describe('formatarTempo', () => {
  it('formata minutos e horas', () => {
    expect(formatarTempo(125)).toBe('02:05')
    expect(formatarTempo(3725)).toBe('1:02:05')
    expect(formatarTempo(-3)).toBe('00:00')
  })
})
