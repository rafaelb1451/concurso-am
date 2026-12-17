import { useEffect, useState } from 'react'
import { ShieldCheck } from 'lucide-react'
import { EVENTO_CONSENTIMENTO, gravarConsentimento, lerConsentimento } from './consentimento'

/** Banner de aceite da Política de Privacidade, exibido ao abrir o app até a pessoa responder. */
export default function AvisoCookies() {
  const [respondido, setRespondido] = useState(() => lerConsentimento() !== null)

  useEffect(() => {
    const atualizar = () => setRespondido(lerConsentimento() !== null)
    window.addEventListener(EVENTO_CONSENTIMENTO, atualizar)
    return () => window.removeEventListener(EVENTO_CONSENTIMENTO, atualizar)
  }, [])

  if (respondido) return null

  return (
    <section
      role="dialog"
      aria-modal="false"
      aria-label="Aviso de privacidade e cookies"
      className="fixed inset-x-3 bottom-3 z-[60] rounded-2xl border border-ink-200 bg-surface p-4 shadow-pop sm:inset-x-auto sm:bottom-5 sm:left-5 sm:w-[26rem] sm:p-5"
    >
      <div className="flex items-start gap-3">
        <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-brand-50 text-brand-700">
          <ShieldCheck className="h-5 w-5" aria-hidden="true" />
        </span>
        <div className="min-w-0">
          <h2 className="text-sm font-bold text-ink-900">Sua privacidade</h2>
          <p className="mt-1 text-[13px] leading-relaxed text-ink-600">
            Usamos um cookie para manter você conectado e guardamos no aparelho suas anotações e
            preferências. Se você aceitar, também permitimos anúncios de terceiros nas páginas abertas
            de conteúdo.
          </p>
          <p className="mt-1.5 flex flex-wrap gap-x-4 gap-y-1 text-[13px] font-semibold text-brand-700">
            <a href="/privacidade.html" className="underline underline-offset-2">
              Política de Privacidade
            </a>
            <a href="/termos.html" className="underline underline-offset-2">
              Termos de Uso
            </a>
          </p>
        </div>
      </div>
      <div className="mt-4 grid grid-cols-2 gap-2">
        <button type="button" className="qb-btn-ghost" onClick={() => gravarConsentimento(false)}>
          Só o necessário
        </button>
        <button type="button" className="qb-btn" onClick={() => gravarConsentimento(true)}>
          Aceitar
        </button>
      </div>
    </section>
  )
}
