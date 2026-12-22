import { useEffect, useState } from 'react'
import { ArrowRight, Scale, X } from 'lucide-react'
import { api, type Jurisprudencia } from './api'
import { referenciaJurisprudencia } from './jurisprudenciaFormato'

/** Cards buscados por visita; na tela entram 3 por vez (1 no celular). */
const SORTEADOS = 9
const POR_VEZ = 3

/** Sorteia uma amostra por login. Falha ou lista vazia só deixa a faixa de fora. */
export function useCardsJurisprudencia(usuarioId: number | undefined): Jurisprudencia[] {
  const [cards, setCards] = useState<Jurisprudencia[]>([])
  useEffect(() => {
    setCards([])
    if (!usuarioId) return
    let ativo = true
    api
      .vitrineJurisprudencia(SORTEADOS)
      .then((lista) => ativo && Array.isArray(lista) && setCards(lista))
      .catch(() => undefined)
    return () => {
      ativo = false
    }
  }, [usuarioId])
  return cards
}

/**
 * Faixa de cards de jurisprudência nas outras abas, no lugar em que um site poria um anúncio.
 * É conteúdo do próprio QB: não leva rótulo de publicidade nem se mexe sozinha enquanto a pessoa estuda.
 */
export default function JurisprudenciaCards({
  cards,
  giro,
  onAbrir,
  onFechar,
  className = '',
}: {
  cards: Jurisprudencia[]
  /** Muda a cada troca de aba, para a pessoa ver outros cards. */
  giro: number
  onAbrir: (item: Jurisprudencia, baralho: Jurisprudencia[]) => void
  onFechar: () => void
  className?: string
}) {
  if (cards.length === 0) return null
  const quantos = Math.min(POR_VEZ, cards.length)
  const inicio = (giro * quantos) % cards.length
  const visiveis = Array.from({ length: quantos }, (_, i) => cards[(inicio + i) % cards.length])

  return (
    <aside aria-label="Jurisprudência para lembrar" className={className}>
      <div className="mb-2 flex items-center justify-between gap-3">
        <p className="inline-flex items-center gap-1.5 text-xs font-semibold text-ink-600">
          <Scale className="h-3.5 w-3.5 text-accent-700" aria-hidden="true" />
          Jurisprudência que mais cai
        </p>
        <button
          type="button"
          onClick={onFechar}
          aria-label="Esconder os cards de jurisprudência"
          className="-my-2 inline-flex min-h-11 min-w-11 items-center justify-center rounded-xl text-ink-500 transition-colors hover:bg-ink-100 hover:text-ink-800"
        >
          <X className="h-4 w-4" aria-hidden="true" />
        </button>
      </div>
      <ul className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
        {visiveis.map((item, i) => (
          <li key={item.id} className={i === 0 ? '' : i === 1 ? 'hidden sm:block' : 'hidden lg:block'}>
            <button
              type="button"
              onClick={() => onAbrir(item, cards)}
              className="qb-card-interactive group flex h-full w-full flex-col border-t-4 border-t-accent-400 p-3.5 text-left"
            >
              <span className="text-sm font-bold leading-snug text-brand-900">{referenciaJurisprudencia(item)}</span>
              <span className="mt-1 line-clamp-2 text-[13px] leading-relaxed text-ink-700">{item.enunciado}</span>
              <span className="mt-auto inline-flex items-center gap-1 pt-2 text-[13px] font-semibold text-brand-700">
                Estudar
                <ArrowRight className="h-3.5 w-3.5 transition group-hover:translate-x-1" aria-hidden="true" />
              </span>
            </button>
          </li>
        ))}
      </ul>
    </aside>
  )
}
