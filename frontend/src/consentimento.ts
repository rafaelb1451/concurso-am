/**
 * Escolha de cookies/privacidade. Mesma chave e formato de
 * backend/src/main/resources/publicidade/consentimento.js: a escolha feita no app vale nas
 * páginas públicas de conteúdo (e vice-versa).
 */
export const CHAVE_CONSENTIMENTO = 'qb_consentimento'
const VERSAO = 1
const VALIDADE_MS = 180 * 24 * 60 * 60 * 1000
export const EVENTO_CONSENTIMENTO = 'qb-consentimento'

/** true = aceitou, false = só o necessário, null = ainda não respondeu (ou venceu). */
export function lerConsentimento(): boolean | null {
  try {
    const c = JSON.parse(localStorage.getItem(CHAVE_CONSENTIMENTO) ?? 'null') as {
      versao?: number
      anuncios?: boolean
      em?: number
    } | null
    if (c && c.versao === VERSAO && typeof c.em === 'number' && Date.now() - c.em < VALIDADE_MS) {
      return c.anuncios === true
    }
  } catch {
    // armazenamento bloqueado ou inválido: pergunta de novo
  }
  return null
}

export function gravarConsentimento(aceitou: boolean): void {
  try {
    localStorage.setItem(CHAVE_CONSENTIMENTO, JSON.stringify({ versao: VERSAO, anuncios: aceitou, em: Date.now() }))
  } catch {
    // sem armazenamento, a escolha vale só para esta página
  }
  window.dispatchEvent(new Event(EVENTO_CONSENTIMENTO))
}
