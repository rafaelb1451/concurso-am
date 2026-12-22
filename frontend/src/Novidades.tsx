import { useEffect, useRef, useState, type ComponentType } from 'react'
import { BookOpen, PenLine, Scale, Sparkles, X } from 'lucide-react'
import type { Usuario } from './api'
import { EVENTO_CONSENTIMENTO, lerConsentimento } from './consentimento'
import { CHAVE_NOVIDADES, NOVIDADES } from './novidades'

const ICONES: Record<string, ComponentType<{ className?: string }>> = {
  jurisprudencia: Scale,
  questoes: BookOpen,
  discursiva: PenLine,
}

function jaVisto(): boolean {
  try {
    return localStorage.getItem(CHAVE_NOVIDADES) === NOVIDADES.id
  } catch {
    return false
  }
}

/**
 * "O que mudou": aparece uma vez por versão, depois de respondido o aviso de cookies, para quem está
 * logado e para o visitante que está voltando. Visitante novo não vê: nada "mudou" para ele, e um
 * popup na chegada atrapalha a primeira visita e a busca no celular.
 */
export default function Novidades({
  usuario,
  voltando = false,
  onEntrar,
}: {
  usuario: Usuario | null
  voltando?: boolean
  onEntrar?: () => void
}) {
  const [visto, setVisto] = useState(jaVisto)
  const [cookiesRespondidos, setCookiesRespondidos] = useState(() => lerConsentimento() !== null)
  const botao = useRef<HTMLButtonElement>(null)
  const dialogo = useRef<HTMLDivElement>(null)
  const aberto = (!!usuario || voltando) && !visto && cookiesRespondidos

  useEffect(() => {
    const atualizar = () => setCookiesRespondidos(lerConsentimento() !== null)
    window.addEventListener(EVENTO_CONSENTIMENTO, atualizar)
    return () => window.removeEventListener(EVENTO_CONSENTIMENTO, atualizar)
  }, [])

  function fechar() {
    try {
      localStorage.setItem(CHAVE_NOVIDADES, NOVIDADES.id)
    } catch {
      // sem armazenamento, volta a aparecer na próxima visita
    }
    setVisto(true)
  }

  useEffect(() => {
    if (!aberto) return
    const anterior = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    botao.current?.focus()
    const aoTeclar = (e: KeyboardEvent) => {
      if (e.key === 'Escape') fechar()
      if (e.key === 'Tab') {
        // mantém o foco dentro do diálogo, alternando entre os botões
        e.preventDefault()
        const botoes = Array.from(dialogo.current?.querySelectorAll('button') ?? [])
        const atual = botoes.indexOf(document.activeElement as HTMLButtonElement)
        botoes[(atual + (e.shiftKey ? -1 : 1) + botoes.length) % botoes.length]?.focus()
      }
    }
    document.addEventListener('keydown', aoTeclar)
    return () => {
      document.body.style.overflow = anterior
      document.removeEventListener('keydown', aoTeclar)
    }
  }, [aberto])

  if (!aberto) return null

  return (
    <div className="fixed inset-0 z-[70] flex items-end justify-center bg-brand-900/50 p-0 backdrop-blur-[2px] sm:items-center sm:p-6">
      <div
        ref={dialogo}
        role="dialog"
        aria-modal="true"
        aria-labelledby="novidades-titulo"
        className="flex max-h-[92dvh] w-full flex-col overflow-hidden rounded-t-3xl bg-surface shadow-pop sm:max-w-lg sm:rounded-3xl"
      >
        <header className="relative bg-brand-800 px-6 pb-5 pt-6 text-white">
          <button
            type="button"
            onClick={fechar}
            aria-label="Fechar"
            className="absolute right-3 top-3 inline-flex h-9 w-9 items-center justify-center rounded-lg text-white/70 transition-colors hover:bg-white/10 hover:text-white"
          >
            <X className="h-5 w-5" aria-hidden="true" />
          </button>
          <span className="inline-flex items-center gap-1.5 rounded-full bg-accent-400/20 px-2.5 py-1 text-[11px] font-bold uppercase tracking-wide text-accent-200">
            <Sparkles className="h-3.5 w-3.5" aria-hidden="true" />
            Novidades
          </span>
          <h2 id="novidades-titulo" className="mt-3 text-xl font-bold tracking-tight">
            O que mudou
          </h2>
          <p className="mt-1 text-[13px] text-brand-100">Melhorias para os seus estudos.</p>
        </header>

        <ul className="divide-y divide-ink-100 overflow-y-auto px-6 py-2">
          {NOVIDADES.itens.map((item) => {
            const Icone = ICONES[item.icone] ?? Sparkles
            return (
              <li key={item.titulo} className="flex items-start gap-3.5 py-4">
                <span className="mt-0.5 flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-brand-50 text-brand-700">
                  <Icone className="h-5 w-5" />
                </span>
                <div className="min-w-0">
                  <p className="text-sm font-bold text-ink-900">{item.titulo}</p>
                  <p className="mt-0.5 text-[13px] leading-relaxed text-ink-600">{item.texto}</p>
                </div>
              </li>
            )
          })}
        </ul>

        <footer className="border-t border-ink-100 bg-ink-50/60 px-6 py-4">
          {usuario ? (
            <button ref={botao} type="button" className="qb-btn w-full" onClick={fechar}>
              Entendi
            </button>
          ) : (
            <div className="grid grid-cols-2 gap-2">
              <button type="button" className="qb-btn-ghost" onClick={fechar}>
                Agora não
              </button>
              <button
                ref={botao}
                type="button"
                className="qb-btn"
                onClick={() => {
                  fechar()
                  onEntrar?.()
                }}
              >
                Entrar para comentar
              </button>
            </div>
          )}
        </footer>
      </div>
    </div>
  )
}
