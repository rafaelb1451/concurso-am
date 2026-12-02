import { useMemo, useState, type FormEvent } from 'react'
import { LoaderCircle } from 'lucide-react'
import { api, type MateriaEdital, type PlanoEstudo, type PlanoEstudoRequest } from '../api'
import { ErrorBanner } from '../ui'
import { DIAS_SEMANA, duracao } from './rotulos'

const DIFICULDADES = [
  { valor: 1, rotulo: 'Fácil' },
  { valor: 2, rotulo: 'Média' },
  { valor: 3, rotulo: 'Difícil' },
]

/**
 * Rotina do aluno para um edital: minutos por dia, tamanho do bloco, modo (semanal ou ciclo) e a
 * dificuldade em cada matéria. O servidor valida tudo de novo; aqui só se orienta o preenchimento.
 */
export default function PlanoForm({
  certame,
  materias,
  planoAtual,
  onSalvo,
  onCancelar,
}: {
  certame: string
  materias: MateriaEdital[]
  planoAtual: PlanoEstudo | null
  onSalvo: (plano: PlanoEstudo) => void
  onCancelar?: () => void
}) {
  const mesmoEdital = planoAtual?.certame === certame ? planoAtual : null
  const [minutos, setMinutos] = useState<number[]>(mesmoEdital?.minutosSemana ?? [90, 90, 90, 90, 90, 120, 0])
  const [bloco, setBloco] = useState(mesmoEdital?.blocoMinutos ?? 60)
  const [modo, setModo] = useState<'SEMANAL' | 'CICLO'>(mesmoEdital?.modo ?? 'SEMANAL')
  const [lembrete, setLembrete] = useState(mesmoEdital?.lembreteEmail ?? false)
  const [dificuldades, setDificuldades] = useState<Record<string, number>>(() => {
    const base: Record<string, number> = {}
    materias.forEach((m) => {
      base[m.materia] = mesmoEdital?.dificuldades[m.materia] ?? 2
    })
    return base
  })
  const [salvando, setSalvando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)

  const total = useMemo(() => minutos.reduce((a, b) => a + b, 0), [minutos])

  function mudarMinuto(i: number, valor: string) {
    const n = Math.max(0, Math.min(720, Math.round(Number(valor) || 0)))
    setMinutos((atual) => atual.map((v, j) => (j === i ? n : v)))
  }

  async function salvar(e: FormEvent) {
    e.preventDefault()
    if (total < 25) {
      setErro('Reserve pelo menos 25 minutos na semana.')
      return
    }
    setSalvando(true)
    setErro(null)
    const corpo: PlanoEstudoRequest = {
      certame,
      modo,
      minutosSemana: minutos,
      blocoMinutos: bloco,
      dificuldades,
      lembreteEmail: lembrete,
    }
    try {
      onSalvo(await api.salvarPlanoEstudo(corpo))
    } catch (err) {
      setErro(err instanceof Error ? err.message : 'Não foi possível salvar o plano.')
    } finally {
      setSalvando(false)
    }
  }

  return (
    <form onSubmit={(e) => void salvar(e)} className="space-y-6" aria-label="Plano de estudos">
      {planoAtual && planoAtual.certame !== certame ? (
        <p className="qb-alert-info text-sm">
          Seu plano atual é de <strong>{planoAtual.tituloEdital}</strong>. Salvar aqui troca o plano para este
          edital; o progresso marcado em cada edital continua guardado.
        </p>
      ) : null}

      <fieldset>
        <legend className="qb-section-title">Quanto tempo você tem em cada dia?</legend>
        <p className="qb-hint">Em minutos. Deixe 0 nos dias de folga.</p>
        <div className="mt-3 grid grid-cols-2 gap-3 sm:grid-cols-4 lg:grid-cols-7">
          {DIAS_SEMANA.map((dia, i) => (
            <label key={dia} className="block">
              <span className="qb-label">{dia}</span>
              <input
                type="number"
                inputMode="numeric"
                min={0}
                max={720}
                step={5}
                value={minutos[i]}
                onChange={(e) => mudarMinuto(i, e.target.value)}
                className="qb-input"
              />
            </label>
          ))}
        </div>
        <p className="mt-2 text-sm text-ink-600">
          Total na semana: <strong className="text-ink-900">{duracao(total)}</strong>
        </p>
      </fieldset>

      <div className="grid gap-4 sm:grid-cols-2">
        <label className="block">
          <span className="qb-label">Duração de cada bloco de estudo</span>
          <select value={bloco} onChange={(e) => setBloco(Number(e.target.value))} className="qb-select">
            {[25, 30, 40, 50, 60, 75, 90, 120].map((v) => (
              <option key={v} value={v}>
                {v} minutos
              </option>
            ))}
          </select>
          <span className="qb-hint block">Cada bloco é um tópico: 60% teoria, 40% questões.</span>
        </label>

        <fieldset>
          <legend className="qb-label">Como organizar</legend>
          <div className="grid gap-2">
            <label className="flex cursor-pointer items-start gap-2 rounded-xl border border-ink-200 p-3 has-[:checked]:border-brand-500 has-[:checked]:bg-brand-50">
              <input type="radio" name="modo" checked={modo === 'SEMANAL'} onChange={() => setModo('SEMANAL')} className="mt-1" />
              <span>
                <span className="block text-sm font-semibold text-ink-900">Cronograma semanal</span>
                <span className="block text-xs text-ink-600">Cada dia já vem com as matérias definidas.</span>
              </span>
            </label>
            <label className="flex cursor-pointer items-start gap-2 rounded-xl border border-ink-200 p-3 has-[:checked]:border-brand-500 has-[:checked]:bg-brand-50">
              <input type="radio" name="modo" checked={modo === 'CICLO'} onChange={() => setModo('CICLO')} className="mt-1" />
              <span>
                <span className="block text-sm font-semibold text-ink-900">Ciclo de estudos</span>
                <span className="block text-xs text-ink-600">
                  Uma sequência de matérias que você segue na ordem, sem amarrar matéria a dia da semana. Faltou
                  um dia? O ciclo continua de onde parou.
                </span>
              </span>
            </label>
          </div>
        </fieldset>
      </div>

      <fieldset>
        <legend className="qb-section-title">Como você se sente em cada matéria?</legend>
        <p className="qb-hint">Matéria difícil recebe o dobro do tempo da fácil. O peso de cada uma na prova também conta.</p>
        <ul className="mt-3 divide-y divide-ink-100 rounded-xl border border-ink-200">
          {materias.map((m) => (
            <li key={m.materia} className="flex flex-col gap-2 p-3 sm:flex-row sm:items-center sm:justify-between">
              <span className="text-sm font-medium text-ink-900">
                {m.materia}
                <span className="ml-2 text-xs font-normal text-ink-500">
                  {m.totalTopicos} tópicos · peso {m.peso}
                </span>
              </span>
              <span className="inline-flex rounded-lg border border-ink-200 p-0.5" role="radiogroup" aria-label={`Dificuldade em ${m.materia}`}>
                {DIFICULDADES.map((d) => (
                  <button
                    key={d.valor}
                    type="button"
                    role="radio"
                    aria-checked={dificuldades[m.materia] === d.valor}
                    onClick={() => setDificuldades((atual) => ({ ...atual, [m.materia]: d.valor }))}
                    className={`min-h-9 rounded-md px-3 text-xs font-semibold ${
                      dificuldades[m.materia] === d.valor ? 'bg-brand-700 text-white' : 'text-ink-600 hover:bg-ink-50'
                    }`}
                  >
                    {d.rotulo}
                  </button>
                ))}
              </span>
            </li>
          ))}
        </ul>
      </fieldset>

      <label className="flex items-start gap-2">
        <input type="checkbox" checked={lembrete} onChange={(e) => setLembrete(e.target.checked)} className="mt-1" />
        <span className="text-sm text-ink-700">
          Quero receber por e-mail, às 7h, as tarefas do dia, as revisões atrasadas e o aviso de fim de inscrição.
        </span>
      </label>

      {erro ? <ErrorBanner>{erro}</ErrorBanner> : null}

      <div className="flex flex-wrap gap-2">
        <button type="submit" className="qb-btn" disabled={salvando}>
          {salvando ? <LoaderCircle className="h-4 w-4 animate-spin" aria-hidden="true" /> : null}
          {mesmoEdital ? 'Salvar alterações' : 'Gerar meu cronograma'}
        </button>
        {onCancelar ? (
          <button type="button" className="qb-btn-ghost" onClick={onCancelar}>
            Cancelar
          </button>
        ) : null}
      </div>
    </form>
  )
}
