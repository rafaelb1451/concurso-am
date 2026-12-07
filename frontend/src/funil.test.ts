import { describe, expect, it } from 'vitest'
import { origemAtual } from './funil'

describe('origemAtual', () => {
  it('prefere utm_source e limpa caracteres', () => {
    expect(origemAtual('https://qbconcurso.com.br/?utm_source=Insta<gram>', '')).toBe('instagram')
  })
  it('usa o domínio de quem indicou, sem www', () => {
    expect(origemAtual('https://qbconcurso.com.br/', 'https://www.google.com/search?q=x')).toBe('google.com')
  })
  it('navegação interna e acesso direto ficam sem origem', () => {
    expect(origemAtual('https://qbconcurso.com.br/planos', 'https://qbconcurso.com.br/')).toBe('')
    expect(origemAtual('https://qbconcurso.com.br/', '')).toBe('')
  })
})
