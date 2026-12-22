import { useEffect, useRef, useState } from 'react'
import { ArrowLeft, ArrowRight, ExternalLink, Eye, EyeOff } from 'lucide-react'
import { api, type Jurisprudencia } from './api'
import {
  CLASSES_TOM,
  dataFormatada,
  referenciaJurisprudencia,
  rotuloSituacao,
  rotuloTipo,
} from './jurisprudenciaFormato'

const RELACIONADOS = 5

/**
 * Estudo de um enunciado. Mostra só o que veio da fonte oficial (nada de explicação gerada),
 * com um modo "testar a memória" que esconde o texto e os enunciados da mesma matéria.
 */
export default function JurisprudenciaEstudo({
  item,
  baralho,
  onTrocar,
  onVoltar,
}: {
  item: Jurisprudencia
  /** Cards de onde este saiu; "Próximo card" anda por eles. */
  baralho: Jurisprudencia[]
  onTrocar: (item: Jurisprudencia, baralho: Jurisprudencia[]) => void
  onVoltar: () => void
}) {
  const [oculto, setOculto] = useState(false)
  const [relacionados, setRelacionados] = useState<Jurisprudencia[]>([])
  const titulo = useRef<HTMLHeadingElement>(null)

  useEffect(() => {
    titulo.current?.focus({ preventScroll: true })
    window.scrollTo?.({ top: 0 })
  }, [item.id])

  useEffect(() => {
    let atual = true
    setRelacionados([])
    const filtro = item.materia ? { materia: item.materia } : { tribunal: item.tribunal, tipo: item.tipo }
    api
      .jurisprudencias({ ...filtro, tamanho: RELACIONADOS + 1 })
      .then((p) => atual && setRelacionados(p.itens.filter((i) => i.id !== item.id).slice(0, RELACIONADOS)))
      .catch(() => undefined)
    return () => {
      atual = false
    }
  }, [item.id, item.materia, item.tribunal, item.tipo])

  const indice = baralho.findIndex((i) => i.id === item.id)
  const proximo = baralho.length > 1 ? baralho[(indice + 1) % baralho.length] : null
  const situacao = rotuloSituacao(item.situacao)
  const data = dataFormatada(item.dataAprovacaoPublicacao)
  const observacoes = item.observacoes?.trim()

  return (
    <article className="mx-auto max-w-3xl space-y-4">
      <button type="button" className="qb-btn-ghost" onClick={onVoltar}>
        <ArrowLeft className="h-4 w-4" aria-hidden="true" />
        Voltar aos cards
      </button>

      <div className="qb-card border-t-4 border-t-accent-400 p-5 sm:p-7">
        <div className="flex flex-wrap items-center gap-2">
          <span className="qb-chip bg-brand-50 text-brand-800">{rotuloTipo(item.tipo)}</span>
          {situacao ? <span className={`qb-chip ${CLASSES_TOM[situacao.tom]}`}>{situacao.rotulo}</span> : null}
        </div>
        <h1 ref={titulo} tabIndex={-1} className="qb-page-title mt-3 outline-none">
          {referenciaJurisprudencia(item)}
        </h1>
        {item.materia || data ? (
          <p className="mt-1 text-xs font-semibold text-ink-500">
            {item.materia}
            {item.materia && data ? ' · ' : ''}
            {data ? `Aprovação/publicação: ${data}` : ''}
          </p>
        ) : null}

        {oculto ? (
          <p className="mt-5 rounded-xl border border-dashed border-ink-300 bg-ink-50 p-6 text-center text-[15px] text-ink-600">
            O que diz este enunciado? Responda em voz alta ou no papel e depois confira.
          </p>
        ) : (
          <p className="mt-5 whitespace-pre-line text-[17px] leading-relaxed text-ink-900">{item.enunciado}</p>
        )}

        <div className="mt-5 flex flex-wrap items-center gap-2">
          <button type="button" className="qb-btn-ghost" onClick={() => setOculto((o) => !o)}>
            {oculto ? <Eye className="h-4 w-4" aria-hidden="true" /> : <EyeOff className="h-4 w-4" aria-hidden="true" />}
            {oculto ? 'Mostrar o enunciado' : 'Testar a memória'}
          </button>
          {proximo ? (
            <button type="button" className="qb-btn" onClick={() => onTrocar(proximo, baralho)}>
              Próximo card
              <ArrowRight className="h-4 w-4" aria-hidden="true" />
            </button>
          ) : null}
        </div>

        {observacoes && !oculto ? (
          <div className="mt-5 rounded-lg bg-ink-50 p-4">
            <h2 className="mb-1 text-xs font-semibold text-ink-500">Observações da fonte</h2>
            <p className="whitespace-pre-line text-sm leading-relaxed text-ink-800">{observacoes}</p>
          </div>
        ) : null}

        {item.fonteUrl ? (
          <p className="mt-4">
            <a
              href={item.fonteUrl}
              target="_blank"
              rel="noreferrer"
              className="qb-link inline-flex min-h-11 items-center gap-1.5 text-sm"
            >
              Fonte oficial
              <ExternalLink className="h-3.5 w-3.5" aria-hidden="true" />
            </a>
          </p>
        ) : null}
      </div>

      {relacionados.length > 0 ? (
        <section aria-label="Estude também">
          <h2 className="qb-section-title">{item.materia ? 'Mais desta matéria' : 'Mais deste tribunal'}</h2>
          <ul className="mt-3 space-y-2">
            {relacionados.map((r) => (
              <li key={r.id}>
                <button
                  type="button"
                  className="qb-card-interactive block w-full p-3 text-left"
                  onClick={() => onTrocar(r, [item, ...relacionados])}
                >
                  <span className="block text-sm font-bold text-ink-900">{referenciaJurisprudencia(r)}</span>
                  <span className="mt-0.5 line-clamp-2 text-sm text-ink-600">{r.enunciado}</span>
                </button>
              </li>
            ))}
          </ul>
        </section>
      ) : null}
    </article>
  )
}
