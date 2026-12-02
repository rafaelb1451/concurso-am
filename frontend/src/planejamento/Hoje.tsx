import { useCallback, useEffect, useRef, useState } from 'react'
import { CalendarCheck2, Check, CircleDashed, ListChecks, LoaderCircle, Pause, Play, RotateCcw, Settings2 } from 'lucide-react'
import { api, ApiError, type EditalDetalhe, type HojeEstudo, type TarefaEstudo } from '../api'
import { Card, EmptyState, ErrorBanner, InfoBanner, LoadingState, PageHeader, ProgressBar } from '../ui'
import EstatisticasPlano from './EstatisticasPlano'
import PlanoForm from './PlanoForm'
import { TIPOS_TAREFA, cronometro, diaCurto, duracao } from './rotulos'

interface Cronometro {
  tarefa: TarefaEstudo
  inicio: number
  acumulado: number
  rodando: boolean
}

/**
 * Painel do dia: as tarefas do cronograma (teoria, questões e revisões), o cronômetro que
 * registra horas líquidas e os próximos dias. É a tela inicial de quem tem plano.
 */
export default function Hoje({
  onIrEditais,
  onPraticar,
}: {
  onIrEditais: () => void
  onPraticar: (certame: string, materia: string, assunto: string) => void
}) {
  const [hoje, setHoje] = useState<HojeEstudo | null>(null)
  const [semPlano, setSemPlano] = useState(false)
  const [erro, setErro] = useState<string | null>(null)
  const [ocupado, setOcupado] = useState<string | null>(null)
  const [versao, setVersao] = useState(0)
  const [ajustando, setAjustando] = useState<EditalDetalhe | null>(null)
  const [relogio, setRelogio] = useState<Cronometro | null>(null)
  const [agora, setAgora] = useState(() => Date.now())
  const intervalo = useRef<number | null>(null)

  const carregar = useCallback(() => {
    let ativo = true
    setErro(null)
    api
      .hoje()
      .then((h) => {
        if (!ativo) return
        setHoje(h)
        setSemPlano(false)
      })
      .catch((e: unknown) => {
        if (!ativo) return
        if (e instanceof ApiError && e.status === 404) setSemPlano(true)
        else setErro(e instanceof Error ? e.message : 'Falha ao carregar o seu dia.')
      })
    return () => {
      ativo = false
    }
  }, [])

  useEffect(() => carregar(), [carregar, versao])

  useEffect(() => {
    if (relogio?.rodando) {
      intervalo.current = window.setInterval(() => setAgora(Date.now()), 1000)
      return () => {
        if (intervalo.current) window.clearInterval(intervalo.current)
      }
    }
    return undefined
  }, [relogio?.rodando])

  const segundos = relogio
    ? Math.floor((relogio.acumulado + (relogio.rodando ? agora - relogio.inicio : 0)) / 1000)
    : 0

  async function salvarCronometro() {
    if (!relogio) return
    const total = segundos
    const tarefa = relogio.tarefa
    setRelogio(null)
    if (total < 60) return
    try {
      await api.registrarSessao({
        materia: tarefa.materia,
        duracaoSegundos: total,
        tipo: tarefa.tipo,
        chave: tarefa.chave,
      })
      setVersao((v) => v + 1)
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível registrar o tempo.')
    }
  }

  async function concluir(t: TarefaEstudo) {
    setOcupado(t.id)
    try {
      if (relogio?.tarefa.id === t.id) await salvarCronometro()
      if (t.tipo === 'TEORIA' && t.chave) await api.concluirTopico(t.chave)
      else if (t.tipo === 'REVISAO' && t.revisaoId) await api.concluirRevisao(t.revisaoId)
      setVersao((v) => v + 1)
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível concluir a tarefa.')
    } finally {
      setOcupado(null)
    }
  }

  async function abrirAjuste() {
    if (!hoje) return
    try {
      setAjustando(await api.edital(hoje.plano.certame))
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível abrir o plano.')
    }
  }

  if (semPlano) {
    return (
      <div className="space-y-5">
        <PageHeader eyebrow="Hoje" title="Monte seu plano de estudos" />
        <EmptyState
          icon={CalendarCheck2}
          title="Você ainda não tem um cronograma"
          description="Escolha o edital do seu concurso, diga quanto tempo tem por dia e o QB distribui todas as matérias, com revisões no tempo certo."
          action={
            <button type="button" className="qb-btn" onClick={onIrEditais}>
              Escolher meu edital
            </button>
          }
        />
      </div>
    )
  }
  if (erro && !hoje) return <ErrorBanner onRetry={carregar}>{erro}</ErrorBanner>
  if (!hoje) return <LoadingState label="Organizando o seu dia…" lines={5} />

  const pendentes = hoje.tarefas.filter((t) => !t.concluida)
  const pct = hoje.minutosDisponiveis > 0 ? Math.round((hoje.minutosFeitos * 100) / hoje.minutosDisponiveis) : 0

  return (
    <div className="space-y-6">
      <PageHeader
        eyebrow={`Hoje, ${diaCurto(hoje.data)}`}
        title={hoje.plano.tituloEdital}
        description={
          hoje.minutosDisponiveis > 0
            ? `${duracao(hoje.minutosFeitos)} feitos de ${duracao(hoje.minutosDisponiveis)} planejados para hoje.`
            : 'Hoje é dia de folga no seu plano. Se quiser adiantar, as tarefas de amanhã estão abaixo.'
        }
        actions={
          <>
            <button type="button" className="qb-btn-ghost" onClick={() => void abrirAjuste()}>
              <Settings2 className="h-4 w-4" aria-hidden="true" /> Ajustar plano
            </button>
            <button type="button" className="qb-btn-ghost" onClick={onIrEditais}>
              <ListChecks className="h-4 w-4" aria-hidden="true" /> Edital verticalizado
            </button>
          </>
        }
      />

      {hoje.minutosDisponiveis > 0 ? <ProgressBar value={pct} label="Tempo de hoje cumprido" height="h-2.5" /> : null}

      {ajustando ? (
        <Card padded>
          <PlanoForm
            certame={ajustando.edital.certame}
            materias={ajustando.materias}
            planoAtual={hoje.plano}
            onCancelar={() => setAjustando(null)}
            onSalvo={() => {
              setAjustando(null)
              setVersao((v) => v + 1)
            }}
          />
        </Card>
      ) : null}

      {erro ? <ErrorBanner>{erro}</ErrorBanner> : null}
      {hoje.revisoesAtrasadas > 0 ? (
        <InfoBanner>
          Você tem {hoje.revisoesAtrasadas} {hoje.revisoesAtrasadas === 1 ? 'revisão atrasada' : 'revisões atrasadas'}. Elas
          entram primeiro, até 40% do tempo de cada dia, até zerar.
        </InfoBanner>
      ) : null}

      {relogio ? (
        <Card padded className="border-brand-400">
          <div className="flex flex-wrap items-center gap-3">
            <span className="qb-display text-3xl font-bold tabular-nums text-ink-900" aria-live="off">
              {cronometro(segundos)}
            </span>
            <span className="min-w-0 flex-1 text-sm text-ink-700">
              {TIPOS_TAREFA[relogio.tarefa.tipo]}: {relogio.tarefa.titulo}
            </span>
            <button
              type="button"
              className="qb-btn-ghost"
              onClick={() =>
                setRelogio((r) =>
                  r
                    ? r.rodando
                      ? { ...r, rodando: false, acumulado: r.acumulado + (Date.now() - r.inicio) }
                      : { ...r, rodando: true, inicio: Date.now() }
                    : r,
                )
              }
            >
              {relogio.rodando ? <Pause className="h-4 w-4" aria-hidden="true" /> : <Play className="h-4 w-4" aria-hidden="true" />}
              {relogio.rodando ? 'Pausar' : 'Continuar'}
            </button>
            <button type="button" className="qb-btn" onClick={() => void salvarCronometro()}>
              Encerrar e registrar
            </button>
          </div>
          <p className="mt-2 text-xs text-ink-500">Sessões com menos de 1 minuto não são registradas.</p>
        </Card>
      ) : null}

      <section aria-labelledby="titulo-tarefas" className="space-y-3">
        <h2 id="titulo-tarefas" className="qb-section-title">
          Tarefas de hoje {pendentes.length > 0 ? <span className="text-sm font-normal text-ink-500">({pendentes.length} pendentes)</span> : null}
        </h2>
        {hoje.tarefas.length === 0 ? (
          <EmptyState
            icon={CircleDashed}
            title="Nada planejado para hoje"
            description="Seu plano não tem tempo reservado para este dia."
          />
        ) : (
          <ul className="space-y-2">
            {hoje.tarefas.map((t) => (
              <li key={`${t.id}-${t.tipo}`} className={`qb-card flex flex-col gap-3 p-3.5 sm:flex-row sm:items-center ${t.concluida ? 'opacity-70' : ''}`}>
                <span
                  className={`inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-full ${
                    t.concluida ? 'bg-brand-700 text-white' : 'bg-ink-100 text-ink-600'
                  }`}
                  aria-hidden="true"
                >
                  {t.concluida ? <Check className="h-4 w-4" /> : t.tipo === 'REVISAO' ? <RotateCcw className="h-4 w-4" /> : <CircleDashed className="h-4 w-4" />}
                </span>
                <div className="min-w-0 flex-1">
                  <p className={`text-sm font-semibold text-ink-900 ${t.concluida ? 'line-through' : ''}`}>{t.titulo}</p>
                  <p className="text-xs text-ink-500">
                    {TIPOS_TAREFA[t.tipo]}
                    {t.materia ? ` · ${t.materia}` : ''} · {duracao(t.minutos)}
                    {t.concluida ? ' · concluída' : ''}
                    {!t.concluida && t.tipo === 'QUESTOES' && t.chave ? ' · marca sozinha quando você responder as questões' : ''}
                  </p>
                </div>
                {!t.concluida ? (
                  <div className="flex flex-wrap gap-2">
                    {!relogio ? (
                      <button
                        type="button"
                        className="qb-btn-ghost min-h-9 px-3 py-1.5 text-xs"
                        onClick={() => {
                          setAgora(Date.now())
                          setRelogio({ tarefa: t, inicio: Date.now(), acumulado: 0, rodando: true })
                        }}
                      >
                        <Play className="h-3.5 w-3.5" aria-hidden="true" /> Cronometrar
                      </button>
                    ) : null}
                    {t.tipo === 'QUESTOES' || t.tipo === 'REVISAO' ? (
                      <button
                        type="button"
                        className="qb-btn-ghost min-h-9 px-3 py-1.5 text-xs"
                        onClick={() => onPraticar(hoje.plano.certame, t.materia ?? '', t.assunto ?? '')}
                      >
                        {t.tipo === 'QUESTOES' ? `Fazer ${t.questoes} questões` : 'Revisar com questões'}
                      </button>
                    ) : null}
                    {t.tipo !== 'QUESTOES' ? (
                      <button
                        type="button"
                        className="qb-btn min-h-9 px-3 py-1.5 text-xs"
                        disabled={ocupado === t.id || (t.tipo === 'REVISAO' && !t.revisaoId)}
                        onClick={() => void concluir(t)}
                      >
                        {ocupado === t.id ? <LoaderCircle className="h-3.5 w-3.5 animate-spin" aria-hidden="true" /> : <Check className="h-3.5 w-3.5" aria-hidden="true" />}
                        Concluir
                      </button>
                    ) : null}
                  </div>
                ) : null}
              </li>
            ))}
          </ul>
        )}
      </section>

      {hoje.plano.modo === 'CICLO' && hoje.plano.ciclo.length > 0 ? (
        <section aria-labelledby="titulo-ciclo">
          <h2 id="titulo-ciclo" className="qb-section-title">Seu ciclo de estudos</h2>
          <p className="qb-hint">A sequência avança a cada bloco concluído, não importa o dia da semana.</p>
          <ol className="mt-2 flex flex-wrap gap-2">
            {hoje.plano.ciclo.map((m, i) => (
              <li
                key={`${m}-${i}`}
                className={`qb-chip ${i === hoje.plano.cicloPosicao ? 'bg-brand-700 text-white' : 'bg-ink-100 text-ink-700'}`}
                aria-current={i === hoje.plano.cicloPosicao ? 'step' : undefined}
              >
                {i + 1}. {m}
              </li>
            ))}
          </ol>
        </section>
      ) : null}

      <section aria-labelledby="titulo-proximos" className="space-y-2">
        <h2 id="titulo-proximos" className="qb-section-title">Próximos dias</h2>
        <ul className="grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
          {hoje.proximosDias.map((d) => (
            <li key={d.data} className="qb-card p-3.5">
              <p className="flex items-baseline justify-between text-sm">
                <span className="font-semibold capitalize text-ink-900">{diaCurto(d.data)}</span>
                <span className="text-xs text-ink-500">{d.minutosDisponiveis ? duracao(d.minutosPlanejados) : 'folga'}</span>
              </p>
              <ul className="mt-1.5 space-y-0.5 text-xs text-ink-600">
                {d.tarefas.filter((t) => t.tipo !== 'QUESTOES').slice(0, 5).map((t) => (
                  <li key={`${t.id}-${t.tipo}`} className="truncate">
                    {t.tipo === 'REVISAO' ? '↻ ' : '• '}
                    {t.titulo}
                  </li>
                ))}
                {d.tarefas.filter((t) => t.tipo !== 'QUESTOES').length > 5 ? (
                  <li>e mais {d.tarefas.filter((t) => t.tipo !== 'QUESTOES').length - 5}</li>
                ) : null}
              </ul>
            </li>
          ))}
        </ul>
      </section>

      <EstatisticasPlano versao={versao} />
    </div>
  )
}
