import { useEffect, useState } from 'react'
import { api, type EstatisticasEstudo } from '../api'
import { Card, ErrorBanner, LoadingState, ProgressBar, StatCard } from '../ui'
import { TIPOS_TAREFA, dataBr, duracao } from './rotulos'

/**
 * Avanço no edital, desempenho por matéria e tópico e constância. Uma só cor (a primária) em
 * escala de intensidade: os números ficam sempre em texto, a cor só reforça.
 */
export default function EstatisticasPlano({ versao = 0 }: { versao?: number }) {
  const [dados, setDados] = useState<EstatisticasEstudo | null>(null)
  const [erro, setErro] = useState<string | null>(null)

  useEffect(() => {
    let ativo = true
    api
      .estatisticasEstudo()
      .then((d) => ativo && setDados(d))
      .catch((e: unknown) => ativo && setErro(e instanceof Error ? e.message : 'Falha ao carregar as estatísticas.'))
    return () => {
      ativo = false
    }
  }, [versao])

  if (erro) return <ErrorBanner>{erro}</ErrorBanner>
  if (!dados) return <LoadingState label="Calculando suas estatísticas…" />

  const metaPct = dados.metaSemanalMinutos > 0 ? Math.round((dados.minutosSemana * 100) / dados.metaSemanalMinutos) : 0
  const maxDia = Math.max(1, ...dados.ultimos28Dias.map((d) => d.minutos))

  return (
    <section className="space-y-4" aria-labelledby="titulo-estatisticas">
      <h2 id="titulo-estatisticas" className="qb-section-title">Seu progresso</h2>
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        <StatCard label="Avanço no edital" value={`${dados.percentual}%`} hint={`${dados.estudados} de ${dados.totalTopicos} tópicos`} destaque />
        <StatCard
          label="Sequência de estudo"
          value={`${dados.sequenciaDias} ${dados.sequenciaDias === 1 ? 'dia' : 'dias'}`}
          hint={`Recorde: ${dados.melhorSequencia}`}
        />
        <StatCard
          label="Nesta semana"
          value={duracao(dados.minutosSemana)}
          hint={dados.metaSemanalMinutos ? `Meta: ${duracao(dados.metaSemanalMinutos)} (${metaPct}%)` : undefined}
        />
        <StatCard
          label="Revisões"
          value={`${dados.revisoesFeitas} feitas`}
          hint={dados.revisoesPendentes ? `${dados.revisoesPendentes} para fazer até hoje` : 'Nenhuma pendente'}
        />
      </div>

      {dados.metaSemanalMinutos > 0 ? (
        <Card padded>
          <p className="text-sm font-semibold text-ink-800">Meta semanal</p>
          <ProgressBar value={metaPct} label="Meta semanal cumprida" className="mt-2" height="h-2.5" />
          <p className="mt-1.5 text-xs text-ink-500">
            {duracao(dados.minutosSemana)} de {duracao(dados.metaSemanalMinutos)} · total desde o início:{' '}
            {duracao(dados.minutosTotais)}
            {Object.entries(dados.minutosPorTipo).length > 0
              ? ` (${Object.entries(dados.minutosPorTipo)
                  .map(([t, m]) => `${t in TIPOS_TAREFA ? TIPOS_TAREFA[t as keyof typeof TIPOS_TAREFA] : 'livre'}: ${duracao(m)}`)
                  .join(', ')})`
              : ''}
          </p>
        </Card>
      ) : null}

      <Card padded>
        <p className="text-sm font-semibold text-ink-800">Últimos 28 dias</p>
        <p className="text-xs text-ink-500">Minutos de estudo registrados por dia (passe o mouse para ver o número).</p>
        <div className="mt-3 flex h-20 items-end gap-[2px]" role="img" aria-label="Minutos estudados por dia nos últimos 28 dias">
          {dados.ultimos28Dias.map((d) => (
            <div
              key={d.data}
              title={`${dataBr(d.data)}: ${d.minutos} min, ${d.questoes} questões`}
              className="flex-1 rounded-t-[4px] bg-brand-600"
              style={{ height: `${d.minutos === 0 ? 2 : Math.max(6, (d.minutos * 100) / maxDia)}%`, opacity: d.minutos === 0 ? 0.25 : 1 }}
            />
          ))}
        </div>
        <table className="sr-only">
          <caption>Minutos e questões por dia</caption>
          <tbody>
            {dados.ultimos28Dias.map((d) => (
              <tr key={d.data}>
                <th scope="row">{dataBr(d.data)}</th>
                <td>{d.minutos} minutos</td>
                <td>{d.questoes} questões</td>
              </tr>
            ))}
          </tbody>
        </table>
      </Card>

      <Card padded>
        <p className="text-sm font-semibold text-ink-800">Por matéria</p>
        <div className="mt-3 overflow-x-auto">
          <table className="w-full min-w-[520px] text-sm">
            <thead>
              <tr className="text-left text-xs text-ink-500">
                <th className="py-2 font-semibold">Matéria</th>
                <th className="w-40 py-2 font-semibold">Edital</th>
                <th className="py-2 text-right font-semibold">Questões</th>
                <th className="py-2 text-right font-semibold">Acertos</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-ink-100">
              {dados.materias.map((m) => (
                <tr key={m.materia}>
                  <td className="py-2 pr-3 text-ink-900">{m.materia}</td>
                  <td className="py-2 pr-3">
                    <ProgressBar value={m.percentual} label={`Avanço em ${m.materia}`} />
                    <span className="text-xs text-ink-500">{m.estudados}/{m.topicos} tópicos</span>
                  </td>
                  <td className="py-2 text-right text-ink-700">{m.respondidas}</td>
                  <td className="py-2 text-right font-semibold text-ink-900">
                    {m.aproveitamento === null ? '—' : `${m.aproveitamento}%`}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>

      <div className="grid gap-3 md:grid-cols-2">
        <ListaDesempenho titulo="Pontos fortes" vazio="Responda ao menos 5 questões de um tópico para ele aparecer aqui." itens={dados.fortes} />
        <ListaDesempenho titulo="Precisa reforçar" vazio="Ainda sem dados suficientes." itens={dados.fracos} />
      </div>
    </section>
  )
}

function ListaDesempenho({
  titulo,
  vazio,
  itens,
}: {
  titulo: string
  vazio: string
  itens: EstatisticasEstudo['fortes']
}) {
  return (
    <Card padded>
      <p className="text-sm font-semibold text-ink-800">{titulo}</p>
      {itens.length === 0 ? (
        <p className="mt-2 text-xs text-ink-500">{vazio}</p>
      ) : (
        <ul className="mt-2 space-y-2">
          {itens.map((t) => (
            <li key={`${t.materia}-${t.nome}`} className="flex items-baseline justify-between gap-3 text-sm">
              <span className="min-w-0">
                <span className="block truncate text-ink-900">{t.nome}</span>
                <span className="block text-xs text-ink-500">{t.materia}</span>
              </span>
              <span className="shrink-0 font-semibold text-ink-900">
                {t.aproveitamento}% <span className="text-xs font-normal text-ink-500">({t.acertos}/{t.respondidas})</span>
              </span>
            </li>
          ))}
        </ul>
      )}
    </Card>
  )
}
