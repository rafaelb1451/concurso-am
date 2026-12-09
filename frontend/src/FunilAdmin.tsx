import { useState } from 'react'
import { TrendingUp } from 'lucide-react'
import { api, type FunilResumo } from './api'
import type { EventoFunil } from './funil'
import { Card, ErrorBanner } from './ui'

/** Etapas gravadas pelo navegador, as únicas que têm origem. */
const ETAPAS_ORIGEM: { chave: EventoFunil; rotulo: string }[] = [
  { chave: 'visita', rotulo: 'Visitou' },
  { chave: 'pratica_iniciada', rotulo: 'Começou a prática' },
  { chave: 'pratica_concluida', rotulo: 'Terminou a prática' },
  { chave: 'planos_visto', rotulo: 'Viu os planos' },
  { chave: 'cadastro_aberto', rotulo: 'Abriu o cadastro' },
  { chave: 'checkout_iniciado', rotulo: 'Abriu o checkout' },
]

const PERIODOS = [7, 30, 90] as const

function pct(parte: number, todo: number): string {
  if (!todo) return '—'
  const v = (parte * 100) / todo
  return `${v < 10 && v > 0 ? v.toFixed(1).replace('.', ',') : Math.round(v)}%`
}

/**
 * Funil de conversão: visita → prática grátis → planos → conta → checkout → pagamento.
 * As etapas antes da conta são pessoas distintas (id anônimo do navegador); cadastro, checkout
 * criado e pagamento vêm direto do banco. Carrega só quando o admin abre.
 */
export default function FunilAdmin() {
  const [aberto, setAberto] = useState(false)
  const [dias, setDias] = useState<number>(30)
  const [dados, setDados] = useState<FunilResumo | null>(null)
  const [erro, setErro] = useState<string | null>(null)

  async function carregar(periodo = dias) {
    setErro(null)
    try {
      setDados(await api.adminFunil(periodo))
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível carregar o funil.')
    }
  }

  const titulo = (
    <span className="flex items-center gap-2 text-sm font-bold text-ink-900">
      <TrendingUp className="h-4 w-4 text-brand-700" aria-hidden="true" />
      Funil de conversão
    </span>
  )

  if (!aberto) {
    return (
      <Card className="flex flex-wrap items-center justify-between gap-3 p-4">
        {titulo}
        <button
          type="button"
          className="qb-btn-ghost"
          onClick={() => {
            setAberto(true)
            void carregar()
          }}
        >
          Ver funil
        </button>
      </Card>
    )
  }

  const topo = dados?.etapas[0]?.total ?? 0
  const maior = Math.max(1, ...(dados?.etapas.map((e) => e.total) ?? [1]))

  return (
    <Card className="space-y-4 p-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h2>{titulo}</h2>
        <div role="group" aria-label="Período do funil" className="flex gap-1">
          {PERIODOS.map((p) => (
            <button
              key={p}
              type="button"
              aria-pressed={dias === p}
              onClick={() => {
                setDias(p)
                void carregar(p)
              }}
              className={`qb-chip ${dias === p ? 'bg-brand-700 text-white' : 'bg-ink-100 text-ink-700'}`}
            >
              {p} dias
            </button>
          ))}
        </div>
      </div>

      {erro ? <ErrorBanner onRetry={() => void carregar()}>{erro}</ErrorBanner> : null}
      {!dados && !erro ? <p className="text-sm text-ink-500">Carregando…</p> : null}

      {dados ? (
        <>
          <ol className="space-y-2">
            {dados.etapas.map((e, i) => {
              const anterior = i > 0 ? dados.etapas[i - 1].total : 0
              return (
                <li key={e.chave} className="space-y-1">
                  <div className="flex items-baseline justify-between gap-3 text-sm">
                    <span className="text-ink-700">{e.rotulo}</span>
                    <span className="shrink-0 tabular-nums">
                      <strong className="text-ink-900">{e.total}</strong>
                      <span className="ml-2 text-xs text-ink-500">
                        {i === 0 ? '' : `${pct(e.total, anterior)} da etapa anterior · ${pct(e.total, topo)} do total`}
                      </span>
                    </span>
                  </div>
                  <div className="h-2 rounded-full bg-ink-100" aria-hidden="true">
                    <div
                      className="h-2 rounded-full bg-brand-600"
                      style={{ width: `${Math.max(e.total ? 2 : 0, (e.total * 100) / maior)}%` }}
                    />
                  </div>
                </li>
              )
            })}
          </ol>

          <div>
            <h3 id="funil-origens" className="qb-label">Até onde cada origem chegou</h3>
            {dados.origens.length === 0 ? (
              <p className="mt-1 text-sm text-ink-500">Nenhum evento registrado no período.</p>
            ) : (
              <div
                role="region"
                aria-labelledby="funil-origens"
                tabIndex={0}
                className="mt-1 max-h-96 overflow-auto"
              >
                <table className="w-full min-w-[640px] border-collapse text-sm">
                  <thead className="sticky top-0 bg-surface">
                    <tr className="border-b border-ink-200 text-xs text-ink-500">
                      <th scope="col" className="py-2 pr-3 text-left font-semibold">Origem</th>
                      {ETAPAS_ORIGEM.map((e) => (
                        <th key={e.chave} scope="col" className="px-2 py-2 text-right font-semibold">
                          {e.rotulo}
                        </th>
                      ))}
                    </tr>
                  </thead>
                  <tbody>
                    {dados.origens.map((o) => (
                      <tr key={o.origem} className="border-b border-ink-100">
                        <th scope="row" className="min-w-28 max-w-48 break-words py-2 pr-3 text-left align-top font-medium text-ink-900">
                          {o.origem}
                        </th>
                        {ETAPAS_ORIGEM.map(({ chave }) => {
                          const total = o.etapas[chave]
                          const visitas = o.etapas.visita
                          return (
                            <td key={chave} className="px-2 py-2 text-right align-top tabular-nums text-ink-900">
                              {total}
                              {/* acima das visitas (aluno logado vendo os planos) a taxa não diz nada */}
                              {chave !== 'visita' && total > 0 && total <= visitas ? (
                                <span className="block text-xs text-ink-500">{pct(total, visitas)}</span>
                              ) : null}
                            </td>
                          )
                        })}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          <p className="text-xs leading-relaxed text-ink-500">
            A origem é o <code>utm_source</code> do link ou o site de onde a pessoa veio, e vale para
            aquela visita: quem volta depois por conta própria conta em “direto”. A porcentagem é
            sobre quem visitou pela mesma origem; a lista mostra até 50. Conta criada e pagamento não
            têm origem, por privacidade.
          </p>
          <p className="text-xs leading-relaxed text-ink-500">
            Antes da conta, cada número é de pessoas distintas (id anônimo do navegador, sem IP nem
            cookie de terceiros; quem ativa “não rastrear” fica de fora). Conta, checkout criado e
            pagamento vêm direto do banco. Etapas podem não somar em funil perfeito: um aluno logado
            vê os planos sem passar pela prática grátis.
          </p>
        </>
      ) : null}
    </Card>
  )
}
