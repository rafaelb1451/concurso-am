import { useEffect, useState } from 'react'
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
      className="fixed inset-x-0 bottom-0 z-[60] border-t border-ink-200 bg-surface p-4 shadow-lg sm:inset-x-4 sm:bottom-4 sm:mx-auto sm:max-w-3xl sm:rounded-2xl sm:border"
    >
      <p className="text-[13px] leading-relaxed text-ink-700">
        Usamos um cookie para manter você conectado e guardamos no aparelho suas anotações e preferências.
        Se você aceitar, também permitimos anúncios de terceiros nas páginas abertas de conteúdo. Leia a{' '}
        <a href="/privacidade.html" className="font-semibold text-brand-700 underline">
          Política de Privacidade
        </a>
        .
      </p>
      <div className="mt-3 flex flex-col gap-2 sm:flex-row sm:justify-end">
        <button type="button" className="qb-btn-ghost min-h-11" onClick={() => gravarConsentimento(false)}>
          Só o necessário
        </button>
        <button type="button" className="qb-btn min-h-11" onClick={() => gravarConsentimento(true)}>
          Aceitar
        </button>
      </div>
    </section>
  )
}
