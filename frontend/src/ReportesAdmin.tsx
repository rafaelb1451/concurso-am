import { useState } from 'react'
import { Flag } from 'lucide-react'
import { api, type ReporteAdmin, type StatusReporte } from './api'
import { Card, ErrorBanner } from './ui'

const LETRAS = ['A', 'B', 'C', 'D', 'E']
const MOTIVO: Record<string, string> = {
  GABARITO: 'Gabarito errado',
  ENUNCIADO: 'Erro no enunciado',
  ALTERNATIVAS: 'Erro nas alternativas',
  COMENTARIO: 'Comentário',
  DESATUALIZADA: 'Desatualizada',
  OUTRO: 'Outro',
}

/** Fila de reportes de erro enviados pelos alunos (carrega só quando o admin abre). */
export default function ReportesAdmin() {
  const [aberto, setAberto] = useState(false)
  const [filtro, setFiltro] = useState<StatusReporte | 'TODOS'>('ABERTO')
  const [lista, setLista] = useState<ReporteAdmin[] | null>(null)
  const [erro, setErro] = useState<string | null>(null)
  const [respostas, setRespostas] = useState<Record<number, string>>({})

  async function carregar(status: StatusReporte | 'TODOS' = filtro) {
    setErro(null)
    try {
      setLista(await api.adminReportes(status))
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível carregar os reportes.')
    }
  }

  async function tratar(id: number, status: StatusReporte) {
    try {
      await api.adminTratarReporte(id, status, respostas[id] ?? '')
      await carregar()
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível atualizar o reporte.')
    }
  }

  if (!aberto) {
    return (
      <Card className="flex flex-wrap items-center justify-between gap-3 p-4">
        <div className="flex items-center gap-2 text-sm font-semibold text-ink-800">
          <Flag className="h-4 w-4 text-brand-700" aria-hidden="true" />
          Reportes de erro em questões
        </div>
        <button
          type="button"
          className="qb-btn-ghost"
          onClick={() => {
            setAberto(true)
            void carregar()
          }}
        >
          Abrir fila
        </button>
      </Card>
    )
  }

  return (
    <Card className="space-y-3 p-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h2 className="flex items-center gap-2 text-sm font-bold text-ink-900">
          <Flag className="h-4 w-4 text-brand-700" aria-hidden="true" />
          Reportes de erro em questões
        </h2>
        <div role="group" aria-label="Filtrar reportes" className="flex flex-wrap gap-1">
          {(['ABERTO', 'RESOLVIDO', 'DESCARTADO', 'TODOS'] as const).map((s) => (
            <button
              key={s}
              type="button"
              aria-pressed={filtro === s}
              onClick={() => {
                setFiltro(s)
                void carregar(s)
              }}
              className={`qb-chip ${filtro === s ? 'bg-brand-700 text-white' : 'bg-ink-100 text-ink-700'}`}
            >
              {s.toLowerCase()}
            </button>
          ))}
        </div>
      </div>
      {erro ? <ErrorBanner>{erro}</ErrorBanner> : null}
      {lista === null ? <p className="text-sm text-ink-500">Carregando…</p> : null}
      {lista && lista.length === 0 ? <p className="text-sm text-ink-500">Nenhum reporte neste filtro.</p> : null}
      <ul className="space-y-3">
        {lista?.map((r) => (
          <li key={r.id} className="rounded-xl border border-ink-200 p-3">
            <div className="flex flex-wrap items-center gap-2 text-[11px] font-semibold text-ink-600">
              <span className="qb-chip bg-accent-50 text-ink-800">{MOTIVO[r.motivo] ?? r.motivo}</span>
              <span>#{r.questaoId}</span>
              <span>{[r.materia, r.assunto, r.banca].filter(Boolean).join(' · ')}</span>
              <span>{new Date(r.criadoEm).toLocaleString('pt-BR')}</span>
              <span className="uppercase">{r.status.toLowerCase()}</span>
            </div>
            {r.descricao ? (
              <p className="mt-2 rounded-lg bg-ink-50 px-3 py-2 text-sm text-ink-800">“{r.descricao}”</p>
            ) : null}
            <details className="mt-2 text-sm text-ink-700">
              <summary className="cursor-pointer text-xs font-semibold text-brand-700">Ver questão</summary>
              <p className="mt-2 whitespace-pre-line">{r.enunciado}</p>
              <ol className="mt-2 space-y-1">
                {r.alternativas.map((a, i) => (
                  <li key={i} className={i === r.correta ? 'font-semibold text-ok-700' : ''}>
                    {LETRAS[i] ?? i + 1}) {a}
                  </li>
                ))}
              </ol>
            </details>
            {r.status === 'ABERTO' ? (
              <div className="mt-2 space-y-2">
                <input
                  aria-label="Anotação do tratamento"
                  value={respostas[r.id] ?? ''}
                  onChange={(e) => setRespostas((p) => ({ ...p, [r.id]: e.target.value }))}
                  placeholder="Anotação (ex.: corrigido na rev-12)"
                  className="w-full rounded-lg border border-ink-200 px-3 py-2 text-sm"
                />
                <div className="flex flex-wrap gap-2">
                  <button type="button" className="qb-btn" onClick={() => void tratar(r.id, 'RESOLVIDO')}>
                    Marcar resolvido
                  </button>
                  <button type="button" className="qb-btn-ghost" onClick={() => void tratar(r.id, 'DESCARTADO')}>
                    Descartar
                  </button>
                </div>
              </div>
            ) : r.resposta ? (
              <p className="mt-2 text-xs text-ink-600">Anotação: {r.resposta}</p>
            ) : null}
          </li>
        ))}
      </ul>
    </Card>
  )
}
