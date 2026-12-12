import { lerConsentimento } from './consentimento'

/**
 * Funil de conversão anônimo (POST /api/publico/evento).
 *
 * Sem cookie, sem IP gravado e sem ligação com a conta: o "visitante" é um id aleatório guardado
 * no localStorage, só para o servidor contar pessoas distintas em vez de cliques. Respeita o
 * "Do Not Track"/GPC do navegador. Qualquer falha é engolida: telemetria nunca atrapalha o aluno.
 */
export type EventoFunil =
  | 'visita'
  | 'pratica_iniciada'
  | 'pratica_concluida'
  | 'planos_visto'
  | 'cadastro_aberto'
  | 'checkout_iniciado'

const CHAVE_VISITANTE = 'qb_visitante'
const CHAVE_ORIGEM = 'qb_origem'
const PREFIXO_ENVIADO = 'qb_funil_'

function armazenado(area: 'local' | 'session', chave: string, gerar?: () => string): string | null {
  try {
    const s = area === 'local' ? window.localStorage : window.sessionStorage
    const atual = s.getItem(chave)
    if (atual || !gerar) return atual
    const novo = gerar()
    s.setItem(chave, novo)
    return novo
  } catch {
    return null
  }
}

function novoId(): string {
  if (typeof crypto !== 'undefined' && 'randomUUID' in crypto) return crypto.randomUUID()
  return `${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 12)}`
}

/** utm_source da URL ou o domínio de quem mandou o visitante; "direto" fica nulo. */
export function origemAtual(href: string, referrer: string): string {
  try {
    const url = new URL(href)
    const utm = url.searchParams.get('utm_source')
    if (utm) return utm.toLowerCase().replace(/[^a-z0-9._-]/g, '').slice(0, 60)
    if (!referrer) return ''
    const ref = new URL(referrer)
    if (ref.hostname === url.hostname) return ''
    return ref.hostname.replace(/^www\./, '').toLowerCase().slice(0, 60)
  } catch {
    return ''
  }
}

function rastreioBloqueado(): boolean {
  const nav = navigator as Navigator & { globalPrivacyControl?: boolean }
  return nav.doNotTrack === '1' || nav.globalPrivacyControl === true
}

/** Registra a etapa uma vez por sessão do navegador (fire-and-forget). */
export function registrarEvento(tipo: EventoFunil): void {
  if (import.meta.env.MODE === 'test' || typeof window === 'undefined') return
  try {
    if (rastreioBloqueado() || lerConsentimento() === false) return
    if (armazenado('session', PREFIXO_ENVIADO + tipo)) return
    armazenado('session', PREFIXO_ENVIADO + tipo, () => '1')
    const visitante = armazenado('local', CHAVE_VISITANTE, novoId)
    if (!visitante) return
    const origem = armazenado('session', CHAVE_ORIGEM, () => origemAtual(window.location.href, document.referrer) || '-')
    void fetch('/api/publico/evento', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ tipo, visitante, origem: origem && origem !== '-' ? origem : undefined }),
      keepalive: true,
      credentials: 'omit',
    }).catch(() => undefined)
  } catch {
    // telemetria nunca quebra a tela
  }
}
