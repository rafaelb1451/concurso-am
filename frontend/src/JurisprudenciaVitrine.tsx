import { useCallback, useEffect, useRef, useState, type FocusEvent, type ReactNode } from 'react'
import { ArrowRight, ChevronLeft, ChevronRight, Pause, Play, Shuffle } from 'lucide-react'
import { api, type Jurisprudencia } from './api'
import { referenciaJurisprudencia, rotuloTipo } from './jurisprudenciaFormato'
import { Skeleton } from './ui'

/** Tempo que cada card fica parado antes de a vitrine avançar. */
export const INTERVALO_VITRINE = 4500

function prefereMenosMovimento(): boolean {
  return window.matchMedia?.('(prefers-reduced-motion: reduce)')?.matches ?? false
}

/**
 * Vitrine de flashcards: uma amostra sorteada que passa sozinha, como um anúncio.
 * Para quando a pessoa aponta, navega pelo teclado, toca na faixa, pausa ou troca de aba.
 */
export default function JurisprudenciaVitrine({
  ativa,
  onAbrir,
}: {
  /** Falso enquanto a tela de estudo está aberta: a vitrine fica montada, mas parada. */
  ativa: boolean
  onAbrir: (item: Jurisprudencia, baralho: Jurisprudencia[]) => void
}) {
  const [cards, setCards] = useState<Jurisprudencia[] | null>(null)
  const [sorteio, setSorteio] = useState(0)
  const [pausada, setPausada] = useState(prefereMenosMovimento)
  const [apontada, setApontada] = useState(false)
  const [focada, setFocada] = useState(false)
  const faixa = useRef<HTMLUListElement>(null)
  const posicao = useRef(0)

  useEffect(() => {
    let atual = true
    api
      .vitrineJurisprudencia()
      .then((lista) => {
        if (!atual) return
        setCards(lista)
        faixa.current?.scrollTo?.({ left: 0 })
      })
      // A vitrine é um extra: se falhar, o acervo abaixo continua funcionando.
      .catch(() => atual && setCards((antes) => antes ?? []))
    return () => {
      atual = false
    }
  }, [sorteio])

  const mover = useCallback((sentido: 1 | -1) => {
    const el = faixa.current
    if (!el) return
    const card = el.firstElementChild as HTMLElement | null
    const passo = (card?.offsetWidth ?? 0) + 12
    const fim = el.scrollWidth - el.clientWidth - 4
    let destino = el.scrollLeft + sentido * passo
    if (sentido === 1 && el.scrollLeft >= fim) destino = 0
    else if (sentido === -1 && el.scrollLeft <= 4) destino = el.scrollWidth
    el.scrollTo?.({ left: destino, behavior: prefereMenosMovimento() ? 'auto' : 'smooth' })
  }, [])

  const rodando = ativa && !pausada && !apontada && !focada && Boolean(cards?.length)

  useEffect(() => {
    if (!rodando) return
    const timer = window.setInterval(() => {
      if (!document.hidden) mover(1)
    }, INTERVALO_VITRINE)
    return () => window.clearInterval(timer)
  }, [rodando, mover])

  // Esconder a tela zera a rolagem em alguns navegadores: guarda e devolve.
  useEffect(() => {
    if (ativa) faixa.current?.scrollTo?.({ left: posicao.current })
  }, [ativa])

  if (cards && cards.length === 0) return null

  function aoSairFoco(evento: FocusEvent<HTMLElement>) {
    if (!evento.currentTarget.contains(evento.relatedTarget)) setFocada(false)
  }

  return (
    <section aria-label="Flashcards de jurisprudência" className="rounded-2xl bg-brand-900 p-4 text-white sm:p-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="qb-display text-[22px] leading-tight sm:text-[26px]">Você lembra desta?</h2>
          <p className="mt-1 text-sm text-brand-200">Toque num card para estudar o enunciado.</p>
        </div>
        <div className="flex items-center gap-1">
          <Controle rotulo="Card anterior" onClick={() => mover(-1)}>
            <ChevronLeft className="h-5 w-5" aria-hidden="true" />
          </Controle>
          <Controle rotulo={pausada ? 'Retomar a vitrine' : 'Pausar a vitrine'} onClick={() => setPausada((p) => !p)}>
            {pausada ? <Play className="h-5 w-5" aria-hidden="true" /> : <Pause className="h-5 w-5" aria-hidden="true" />}
          </Controle>
          <Controle rotulo="Próximo card" onClick={() => mover(1)}>
            <ChevronRight className="h-5 w-5" aria-hidden="true" />
          </Controle>
          <Controle rotulo="Sortear outros cards" onClick={() => setSorteio((n) => n + 1)}>
            <Shuffle className="h-5 w-5" aria-hidden="true" />
          </Controle>
        </div>
      </div>

      {!cards ? (
        <div className="mt-4 grid gap-3 sm:grid-cols-3" aria-hidden="true">
          {[0, 1, 2].map((i) => (
            <Skeleton key={i} className="h-64 w-full" />
          ))}
        </div>
      ) : (
        <ul
          ref={faixa}
          className="qb-tab-scroll relative mt-4 flex snap-x gap-3 overflow-x-auto p-1"
          onScroll={(e) => {
            if (ativa) posicao.current = e.currentTarget.scrollLeft
          }}
          onPointerEnter={(e) => e.pointerType === 'mouse' && setApontada(true)}
          onPointerLeave={(e) => e.pointerType === 'mouse' && setApontada(false)}
          // Quem arrasta com o dedo assumiu o controle: a vitrine para até apertar "retomar".
          onPointerDown={(e) => e.pointerType === 'touch' && setPausada(true)}
          onFocus={() => setFocada(true)}
          onBlur={aoSairFoco}
        >
          {cards.map((item) => (
            <li key={item.id} className="w-[85%] shrink-0 snap-start sm:w-[320px]">
              <button
                type="button"
                onClick={() => onAbrir(item, cards)}
                className="group flex h-64 w-full flex-col rounded-[14px] border-t-4 border-accent-400 bg-white p-4 text-left text-ink-900 transition hover:-translate-y-0.5 hover:shadow-pop"
              >
                <span className="text-[15px] font-bold leading-snug text-brand-900">
                  {referenciaJurisprudencia(item)}
                </span>
                <span className="mt-1 line-clamp-1 text-xs font-semibold text-accent-700">
                  {item.materia ?? rotuloTipo(item.tipo)}
                </span>
                <span className="mt-3 line-clamp-5 text-sm leading-relaxed text-ink-700">{item.enunciado}</span>
                <span className="mt-auto inline-flex items-center gap-1.5 pt-2 text-sm font-semibold text-brand-700">
                  Estudar
                  <ArrowRight className="h-4 w-4 transition group-hover:translate-x-1" aria-hidden="true" />
                </span>
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}

function Controle({ rotulo, onClick, children }: { rotulo: string; onClick: () => void; children: ReactNode }) {
  return (
    <button
      type="button"
      aria-label={rotulo}
      title={rotulo}
      onClick={onClick}
      className="inline-flex min-h-11 min-w-11 items-center justify-center rounded-xl text-brand-100 transition-colors hover:bg-white/10 hover:text-white"
    >
      {children}
    </button>
  )
}
