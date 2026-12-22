/** Contagem do texto discursivo. Mesma conta do servidor (DiscursivaTexto.java): quem vale é a dele. */
export const CARACTERES_POR_LINHA = 90

export interface ContagemTexto {
  linhas: number
  caracteres: number
  palavras: number
}

export function contarTexto(texto: string, caracteresPorLinha = CARACTERES_POR_LINHA): ContagemTexto {
  const normal = texto.replace(/\r\n?/g, '\n').replace(/\s+$/, '')
  let linhas = 0
  let palavras = 0
  for (const paragrafo of normal.split('\n')) {
    const p = paragrafo.trim()
    if (!p) continue
    linhas += Math.ceil(p.length / caracteresPorLinha)
    palavras += p.split(/\s+/).length
  }
  return { linhas, caracteres: normal.length, palavras }
}

/** 125 segundos viram "02:05"; passa de uma hora vira "1:02:05". */
export function formatarTempo(segundos: number): string {
  const s = Math.max(0, Math.floor(segundos))
  const h = Math.floor(s / 3600)
  const m = Math.floor((s % 3600) / 60)
  const resto = String(s % 60).padStart(2, '0')
  return h > 0 ? `${h}:${String(m).padStart(2, '0')}:${resto}` : `${String(m).padStart(2, '0')}:${resto}`
}

export const ROTULO_FORMACAO: Record<string, string> = {
  DIREITO: 'Direito',
  TI: 'Tecnologia da Informação',
  DADOS_REGULACAO: 'Dados e Regulação',
  QUALQUER: 'Qualquer formação',
}

export function rotuloTipoTema(tipo: string): string {
  if (tipo === 'REDACAO') return 'Redação'
  return tipo === 'QUESTAO' ? 'Questão discursiva' : 'Situação-problema'
}

/** "até 30 linhas" ou "de 20 a 30 linhas", conforme o formato do tema. */
export function faixaLinhas(limite: number, minimo: number | null): string {
  return minimo ? `de ${minimo} a ${limite} linhas` : `até ${limite} linhas`
}
