import { useState } from 'react'
import { Database } from 'lucide-react'
import { api, type QuestaoAdmin } from './api'
import { Card, ErrorBanner } from './ui'

type Situacao = 'TODAS' | 'ATIVAS' | 'INATIVAS'

/** Busca questões (inclusive as fora de circulação) e tira do ar ou devolve, sem apagar. */
export default function QuestoesAdmin() {
  const [aberto, setAberto] = useState(false)
  const [busca, setBusca] = useState('')
  const [situacao, setSituacao] = useState<Situacao>('TODAS')
  const [lista, setLista] = useState<QuestaoAdmin[] | null>(null)
  const [erro, setErro] = useState<string | null>(null)
  const [buscando, setBuscando] = useState(false)

  async function buscar(s: Situacao = situacao) {
    setBuscando(true)
    setErro(null)
    try {
      setLista(await api.adminQuestoes(busca.trim(), s))
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível buscar as questões.')
    } finally {
      setBuscando(false)
    }
  }

  async function alternar(q: QuestaoAdmin) {
    try {
      const nova = await api.adminDefinirQuestaoAtiva(q.id, !q.ativa)
      setLista((l) => (l ?? []).map((x) => (x.id === nova.id ? nova : x)))
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível atualizar a questão.')
    }
  }

  if (!aberto) {
    return (
      <Card className="flex flex-wrap items-center justify-between gap-3 p-4">
        <div className="flex items-center gap-2 text-sm font-semibold text-ink-800">
          <Database className="h-4 w-4 text-brand-700" aria-hidden="true" />
          Gestão de questões
        </div>
        <button type="button" className="qb-btn-ghost" onClick={() => setAberto(true)}>
          Abrir busca
        </button>
      </Card>
    )
  }

  return (
    <Card className="space-y-3 p-4">
      <h2 className="flex items-center gap-2 text-sm font-bold text-ink-900">
        <Database className="h-4 w-4 text-brand-700" aria-hidden="true" />
        Gestão de questões
      </h2>
      <p className="text-xs text-ink-500">
        O que você decidir aqui vale mesmo depois de um novo deploy, acima das revisões de conteúdo.
      </p>
      <form
        className="flex flex-wrap items-end gap-2"
        onSubmit={(e) => {
          e.preventDefault()
          void buscar()
        }}
      >
        <div className="min-w-0 flex-1">
          <label htmlFor="admin-q-busca" className="qb-label">
            Id, trecho do enunciado, assunto ou banca
          </label>
          <input
            id="admin-q-busca"
            value={busca}
            onChange={(e) => setBusca(e.target.value)}
            placeholder="ex.: 1234 ou crime de peculato"
            className="qb-input"
          />
        </div>
        <div>
          <label htmlFor="admin-q-situacao" className="qb-label">
            Situação
          </label>
          <select
            id="admin-q-situacao"
            value={situacao}
            onChange={(e) => {
              setSituacao(e.target.value as Situacao)
              void buscar(e.target.value as Situacao)
            }}
            className="qb-select"
          >
            <option value="TODAS">Todas</option>
            <option value="ATIVAS">Ativas</option>
            <option value="INATIVAS">Fora de circulação</option>
          </select>
        </div>
        <button type="submit" disabled={buscando} className="qb-btn">
          {buscando ? 'Buscando…' : 'Buscar'}
        </button>
      </form>
      {erro ? <ErrorBanner>{erro}</ErrorBanner> : null}
      {lista && lista.length === 0 ? <p className="text-sm text-ink-500">Nenhuma questão encontrada.</p> : null}
      {lista && lista.length >= 50 ? (
        <p className="text-xs text-ink-500">Mostrando as 50 mais recentes; refine a busca para ver outras.</p>
      ) : null}
      <ul className="space-y-2">
        {lista?.map((q) => (
          <li key={q.id} className={`rounded-xl border p-3 ${q.ativa ? 'border-ink-200' : 'border-ink-200 bg-ink-50'}`}>
            <div className="flex flex-wrap items-center gap-2 text-[11px] font-semibold text-ink-600">
              <span>#{q.id}</span>
              <span>{[q.materia, q.assunto].filter(Boolean).join(' · ')}</span>
              <span>{[q.origem, q.banca, q.ano].filter(Boolean).join(' · ')}</span>
              {!q.ativa ? <span className="qb-chip bg-ink-200 text-ink-700">fora de circulação</span> : null}
            </div>
            <p className="mt-1 whitespace-pre-line break-words text-sm text-ink-800">{q.enunciado}</p>
            <button type="button" onClick={() => void alternar(q)} className="qb-btn-ghost mt-2">
              {q.ativa ? 'Tirar de circulação' : 'Devolver à circulação'}
            </button>
          </li>
        ))}
      </ul>
    </Card>
  )
}
