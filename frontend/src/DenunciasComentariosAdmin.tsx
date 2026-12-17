import { useState } from 'react'
import { MessageSquareWarning } from 'lucide-react'
import { api, type DenunciaComentarioAdmin, type StatusDenuncia } from './api'
import { Card, ErrorBanner } from './ui'

/** Fila de denúncias de comentários de alunos (carrega só quando o admin abre). */
export default function DenunciasComentariosAdmin() {
  const [aberto, setAberto] = useState(false)
  const [filtro, setFiltro] = useState<StatusDenuncia | 'TODOS'>('ABERTA')
  const [lista, setLista] = useState<DenunciaComentarioAdmin[] | null>(null)
  const [erro, setErro] = useState<string | null>(null)

  async function carregar(status: StatusDenuncia | 'TODOS' = filtro) {
    setErro(null)
    try {
      setLista(await api.adminDenuncias(status))
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível carregar as denúncias.')
    }
  }

  async function tratar(id: number, acao: 'REMOVER' | 'DESCARTAR') {
    try {
      await api.adminTratarDenuncia(id, acao)
      await carregar()
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível tratar a denúncia.')
    }
  }

  if (!aberto) {
    return (
      <Card className="flex flex-wrap items-center justify-between gap-3 p-4">
        <div className="flex items-center gap-2 text-sm font-semibold text-ink-800">
          <MessageSquareWarning className="h-4 w-4 text-brand-700" aria-hidden="true" />
          Denúncias de comentários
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
          <MessageSquareWarning className="h-4 w-4 text-brand-700" aria-hidden="true" />
          Denúncias de comentários
        </h2>
        <div role="group" aria-label="Filtrar denúncias" className="flex flex-wrap gap-1">
          {(['ABERTA', 'DESCARTADA', 'TODOS'] as const).map((s) => (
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
      {lista && lista.length === 0 ? <p className="text-sm text-ink-500">Nenhuma denúncia neste filtro.</p> : null}
      <ul className="space-y-3">
        {lista?.map((d) => (
          <li key={d.id} className="rounded-xl border border-ink-200 p-3">
            <div className="flex flex-wrap items-center gap-2 text-[11px] font-semibold text-ink-600">
              <span>questão #{d.questaoId ?? '—'}</span>
              <span>autor: {d.autor ?? '—'}</span>
              <span>{new Date(d.criadaEm).toLocaleString('pt-BR')}</span>
              <span>{d.status.toLowerCase()}</span>
            </div>
            <p className="mt-2 whitespace-pre-line rounded-lg bg-ink-50 px-3 py-2 text-sm text-ink-800">
              {d.texto ?? 'Comentário já removido.'}
            </p>
            {d.motivo ? <p className="mt-1 text-xs text-ink-600">Motivo: “{d.motivo}”</p> : null}
            {d.status === 'ABERTA' ? (
              <div className="mt-2 flex flex-wrap gap-2">
                <button type="button" className="qb-btn" onClick={() => void tratar(d.id, 'REMOVER')}>
                  Remover comentário
                </button>
                <button type="button" className="qb-btn-ghost" onClick={() => void tratar(d.id, 'DESCARTAR')}>
                  Manter e descartar
                </button>
              </div>
            ) : null}
          </li>
        ))}
      </ul>
    </Card>
  )
}
