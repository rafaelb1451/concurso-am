import { useCallback, useEffect, useRef, useState } from 'react'
import { Ban, Gift, Search, ShieldCheck, Tag } from 'lucide-react'
import { api, type AdminUsuario, type Concurso, type Plano } from './api'
import ReportesAdmin from './ReportesAdmin'
import DenunciasComentariosAdmin from './DenunciasComentariosAdmin'
import FunilAdmin from './FunilAdmin'
import VisaoGeralAdmin from './VisaoGeralAdmin'
import QuestoesAdmin from './QuestoesAdmin'
import EditaisAdmin from './planejamento/EditaisAdmin'
import { Card, ErrorBanner, LoadingState, PageHeader, StatCard, SuccessBanner } from './ui'
import Sheet from './Sheet'

type Filtro = 'TODOS' | 'PRO' | 'PENDENTE' | 'GRATUITO'

const FILTROS: { id: Filtro; rotulo: string }[] = [
  { id: 'TODOS', rotulo: 'Todos' },
  { id: 'PRO', rotulo: 'Acesso pago' },
  { id: 'PENDENTE', rotulo: 'Pendentes' },
  { id: 'GRATUITO', rotulo: 'Gratuitos' },
]

/** Situação legível do aluno, com a cor do selo. */
function situacao(u: AdminUsuario): { tipo: Exclude<Filtro, 'TODOS'>; rotulo: string; classe: string } {
  if (u.liberaPro) {
    return { tipo: 'PRO', rotulo: 'ativo', classe: 'bg-brand-100 text-brand-800' }
  }
  if (u.statusAssinatura === 'PENDENTE') {
    return { tipo: 'PENDENTE', rotulo: 'checkout pendente', classe: 'bg-accent-100 text-accent-800' }
  }
  if (u.statusAssinatura === 'EM_ATRASO') {
    return { tipo: 'PENDENTE', rotulo: 'em atraso', classe: 'bg-err-50 text-err-700' }
  }
  if (u.statusAssinatura === 'CANCELADA' || u.statusAssinatura === 'EXPIRADA') {
    return { tipo: 'GRATUITO', rotulo: u.statusAssinatura === 'CANCELADA' ? 'cancelada' : 'expirada', classe: 'bg-ink-100 text-ink-600' }
  }
  return { tipo: 'GRATUITO', rotulo: 'gratuito', classe: 'bg-ink-100 text-ink-600' }
}

function iniciais(nome: string): string {
  const partes = nome.trim().split(/\s+/).filter(Boolean)
  if (partes.length === 0) return '?'
  const primeira = partes[0][0]
  const ultima = partes.length > 1 ? partes[partes.length - 1][0] : ''
  return (primeira + ultima).toUpperCase()
}

/**
 * Painel administrativo: conceder PRO por cortesia/suporte e revogar.
 * Toda ação fica registrada na auditoria do backend (eventos_pagamento).
 */
export default function Admin() {
  const [usuarios, setUsuarios] = useState<AdminUsuario[]>([])
  const [planos, setPlanos] = useState<Plano[]>([])
  const [busca, setBusca] = useState('')
  const [email, setEmail] = useState('')
  const [plano, setPlano] = useState('')
  const [dias, setDias] = useState(30)
  const [carregando, setCarregando] = useState(true)
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)
  const [mensagem, setMensagem] = useState<string | null>(null)
  const [catalogo, setCatalogo] = useState<Concurso[]>([])
  const [editando, setEditando] = useState<AdminUsuario | null>(null)
  const [selecao, setSelecao] = useState<string[]>([])

  const carregar = useCallback(async (filtro?: string) => {
    setCarregando(true)
    setErro(null)
    try {
      const [lista, catalogoC] = await Promise.all([api.adminUsuarios(filtro), api.planos()])
      setUsuarios(lista)
      const pagos = catalogoC.filter((p) => p.pago ?? p.codigo !== 'FREE')
      setPlanos(pagos)
      setPlano((atual) =>
        pagos.some((p) => p.codigo === atual) ? atual : (pagos[0]?.codigo ?? ''),
      )
      const certames = await api.concursos(true)
      setCatalogo(certames.filter((c) => c.id !== 'TODOS'))
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível carregar o painel.')
    } finally {
      setCarregando(false)
    }
  }, [])

  useEffect(() => {
    void carregar()
  }, [carregar])

  async function conceder() {
    setEnviando(true)
    setErro(null)
    setMensagem(null)
    try {
      const r = await api.adminConceder(email.trim(), plano, dias)
      const fim = r.periodoFim ? new Date(r.periodoFim).toLocaleDateString('pt-BR') : '—'
      setMensagem(`${email.trim()} agora tem ${r.plano} até ${fim}.`)
      setEmail('')
      await carregar(busca)
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível conceder o acesso.')
    } finally {
      setEnviando(false)
    }
  }

  async function revogar(alvo: AdminUsuario) {
    if (!window.confirm(`Revogar o acesso de ${alvo.email}?`)) return
    setEnviando(true)
    setErro(null)
    setMensagem(null)
    try {
      await api.adminRevogar(alvo.email)
      setMensagem(`Acesso de ${alvo.email} revogado.`)
      await carregar(busca)
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível revogar.')
    } finally {
      setEnviando(false)
    }
  }

  function abrirCertames(u: AdminUsuario) {
    setEditando(u)
    setSelecao([...(u.certames ?? [])])
    setErro(null)
    setMensagem(null)
  }

  async function salvarCertames() {
    if (!editando) return
    setEnviando(true)
    setErro(null)
    setMensagem(null)
    try {
      const novos = await api.adminDefinirCertames(editando.id, selecao)
      setMensagem(`Certames de ${editando.email} atualizados (${novos.length}).`)
      setEditando(null)
      await carregar(busca)
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível atualizar os certames.')
    } finally {
      setEnviando(false)
    }
  }

  function alternarCertame(id: string) {
    setSelecao((atual) =>
      atual.includes(id) ? atual.filter((c) => c !== id) : [...atual, id],
    )
  }

  const [filtro, setFiltro] = useState<Filtro>('TODOS')
  const emailRef = useRef<HTMLInputElement>(null)

  function prepararConcessao(u: AdminUsuario) {
    setEmail(u.email)
    setMensagem(null)
    window.scrollTo({
      top: 0,
      behavior: window.matchMedia?.('(prefers-reduced-motion: reduce)')?.matches ? 'auto' : 'smooth',
    })
    emailRef.current?.focus({ preventScroll: true })
  }

  const contagem = {
    TODOS: usuarios.length,
    PRO: usuarios.filter((u) => situacao(u).tipo === 'PRO').length,
    PENDENTE: usuarios.filter((u) => situacao(u).tipo === 'PENDENTE').length,
    GRATUITO: usuarios.filter((u) => situacao(u).tipo === 'GRATUITO').length,
  }
  const termo = busca.trim().toLowerCase()
  const visiveis = usuarios.filter(
    (u) =>
      (filtro === 'TODOS' || situacao(u).tipo === filtro) &&
      (!termo || u.nome.toLowerCase().includes(termo) || u.email.toLowerCase().includes(termo)),
  )

  return (
    <div className="space-y-5">
      <PageHeader
        eyebrow="Administração"
        title="Acesso dos alunos"
        description="Conceda ou revogue o acesso manualmente. Cada ação fica registrada na auditoria."
        actions={
          <span className="qb-chip bg-brand-50 text-brand-800 ring-1 ring-inset ring-brand-200">
            <ShieldCheck className="h-3.5 w-3.5" aria-hidden="true" />
            auditoria ativa
          </span>
        }
      />

      {erro ? <ErrorBanner>{erro}</ErrorBanner> : null}
      {mensagem ? <SuccessBanner>{mensagem}</SuccessBanner> : null}

      <VisaoGeralAdmin />

      <div id="admin-alunos" className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        <StatCard label="Alunos" value={String(contagem.TODOS)} hint="cadastrados" />
        <StatCard label="Com acesso pago" value={String(contagem.PRO)} hint="Básico ou Plus ativos" destaque />
        <StatCard label="Checkout pendente" value={String(contagem.PENDENTE)} hint="iniciaram e não pagaram" />
        <StatCard label="Gratuitos" value={String(contagem.GRATUITO)} hint="limite de 10 questões/dia" />
      </div>

      <Card padded>
        <div className="flex flex-wrap items-center gap-2">
          <Gift className="h-4 w-4 text-brand-700" aria-hidden="true" />
          <h2 className="text-sm font-bold text-ink-900">Conceder acesso</h2>
          <span className="text-xs text-ink-500">cortesia, suporte ou pagamento feito por fora</span>
        </div>
        <div className="mt-3 grid gap-3 sm:grid-cols-2 lg:grid-cols-[minmax(0,1fr)_170px_300px_auto] lg:items-end">
          <div className="min-w-0">
            <label htmlFor="admin-email" className="qb-label">
              E-mail do aluno
            </label>
            <input
              ref={emailRef}
              id="admin-email"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="aluno@email.com"
              autoComplete="email"
              className="qb-input"
            />
          </div>
          <div className="min-w-0">
            <label htmlFor="admin-plano" className="qb-label">
              Plano
            </label>
            <select
              id="admin-plano"
              value={plano}
              onChange={(e) => setPlano(e.target.value)}
              className="qb-select"
            >
              {planos.map((p) => (
                <option key={p.codigo} value={p.codigo}>
                  {p.nome}
                </option>
              ))}
            </select>
          </div>
          <div className="min-w-0">
            <label htmlFor="admin-dias" className="qb-label">
              Dias
            </label>
            <div className="flex gap-1.5">
              <input
                id="admin-dias"
                type="number"
                min={1}
                max={3650}
                value={dias}
                onChange={(e) => setDias(Number(e.target.value))}
                className="qb-input w-20 shrink-0"
              />
              {[30, 90, 365].map((d) => (
                <button
                  key={d}
                  type="button"
                  onClick={() => setDias(d)}
                  aria-pressed={dias === d}
                  className={`min-h-11 flex-1 whitespace-nowrap rounded-xl border px-2 text-xs font-semibold transition ${
                    dias === d
                      ? 'border-brand-300 bg-brand-50 text-brand-800'
                      : 'border-ink-200 text-ink-600 hover:border-brand-200'
                  }`}
                >
                  {d === 365 ? '1 ano' : `${d} dias`}
                </button>
              ))}
            </div>
          </div>
          <button
            type="button"
            onClick={() => void conceder()}
            disabled={enviando || !email.trim() || !plano}
            className="qb-btn w-full disabled:opacity-50 lg:w-auto lg:px-6"
          >
            Conceder
          </button>
        </div>
      </Card>

      <Card className="overflow-hidden">
        <div className="flex flex-col gap-3 border-b border-ink-100 p-4 lg:flex-row lg:items-center lg:justify-between">
          <div className="flex flex-wrap gap-1.5" role="group" aria-label="Filtrar por situação">
            {FILTROS.map((f) => (
              <button
                key={f.id}
                type="button"
                onClick={() => setFiltro(f.id)}
                aria-pressed={filtro === f.id}
                className={`inline-flex min-h-9 items-center gap-1.5 rounded-full border px-3 text-xs font-semibold transition ${
                  filtro === f.id
                    ? 'border-brand-700 bg-brand-700 text-white'
                    : 'border-ink-200 bg-surface text-ink-700 hover:border-brand-300'
                }`}
              >
                {f.rotulo}
                <span className={filtro === f.id ? 'text-brand-100' : 'text-ink-400'}>{contagem[f.id]}</span>
              </button>
            ))}
          </div>
          <form
            className="flex gap-2 lg:w-96"
            onSubmit={(evento) => {
              evento.preventDefault()
              void carregar(busca)
            }}
          >
            <label htmlFor="admin-busca" className="sr-only">
              Buscar aluno por nome ou e-mail
            </label>
            <div className="relative min-w-0 flex-1">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-ink-400" aria-hidden="true" />
              <input
                id="admin-busca"
                value={busca}
                onChange={(e) => setBusca(e.target.value)}
                placeholder="Buscar por nome ou e-mail"
                className="qb-input pl-9"
              />
            </div>
            <button type="submit" className="qb-btn-ghost shrink-0" title="Buscar no servidor">
              Buscar
            </button>
          </form>
        </div>

        {carregando ? (
          <LoadingState label="Carregando alunos…" lines={4} className="m-4" />
        ) : visiveis.length === 0 ? (
          <div className="p-6 text-center">
            <p className="text-sm font-semibold text-ink-800">Nenhum aluno neste filtro.</p>
            <p className="mt-1 text-xs text-ink-500">Troque o filtro, ajuste a busca ou conceda acesso pelo e-mail.</p>
          </div>
        ) : (
          <ul className="divide-y divide-ink-100">
            {visiveis.map((u) => {
              const s = situacao(u)
              const certames = u.certames ?? []
              const fim = u.periodoFim ? new Date(u.periodoFim).toLocaleDateString('pt-BR') : null
              return (
                <li
                  key={u.id}
                  className="grid gap-3 px-4 py-3.5 lg:grid-cols-[minmax(0,1.5fr)_11.5rem_minmax(0,1.2fr)_19.5rem] lg:items-center"
                >
                  {/* aluno */}
                  <div className="flex min-w-0 items-center gap-3">
                    <span
                      className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-full text-sm font-bold ${
                        u.admin ? 'bg-brand-800 text-white' : 'bg-ink-100 text-ink-700'
                      }`}
                      aria-hidden="true"
                    >
                      {iniciais(u.nome)}
                    </span>
                    <div className="min-w-0">
                      <p className="flex items-center gap-1.5 truncate text-sm font-bold text-ink-900">
                        <span className="truncate">{u.nome}</span>
                        {u.admin ? <span className="qb-chip shrink-0 bg-accent-100 text-accent-800">admin</span> : null}
                      </p>
                      <p className="truncate text-xs text-ink-500" title={u.email}>{u.email}</p>
                      {u.criadaEm ? (
                        <p className="text-[11px] text-ink-400">
                          desde {new Date(u.criadaEm).toLocaleDateString('pt-BR')}
                        </p>
                      ) : null}
                    </div>
                  </div>

                  {/* plano e situação */}
                  <div className="flex flex-wrap items-center gap-2 lg:block">
                    <span className={`qb-chip ${s.classe}`}>
                      {u.plano} · {s.rotulo}
                    </span>
                    <p className="text-xs text-ink-500 lg:mt-1">{fim ? `até ${fim}` : 'sem prazo'}</p>
                  </div>

                  {/* certames */}
                  <div className="flex min-w-0 flex-wrap gap-1" title={certames.join(', ')}>
                    {certames.length === 0 ? (
                      <span className="text-xs text-ink-400">Sem certames definidos</span>
                    ) : (
                      <>
                        {certames.slice(0, 3).map((c) => (
                          <span key={c} className="qb-chip bg-ink-100 text-ink-700">{c}</span>
                        ))}
                        {certames.length > 3 ? (
                          <button
                            type="button"
                            onClick={() => abrirCertames(u)}
                            className="qb-chip bg-brand-50 text-brand-800 hover:bg-brand-100"
                            aria-label={`Ver os ${certames.length} certames de ${u.nome}`}
                          >
                            +{certames.length - 3}
                          </button>
                        ) : null}
                      </>
                    )}
                  </div>

                  {/* ações */}
                  <div className="flex gap-1.5 lg:justify-end">
                    <button
                      type="button"
                      onClick={() => abrirCertames(u)}
                      className="qb-btn-ghost min-h-10 flex-1 px-3 text-xs lg:flex-none"
                      aria-label={`Certames de ${u.nome}`}
                    >
                      <Tag className="h-3.5 w-3.5" aria-hidden="true" />
                      Certames
                    </button>
                    <button
                      type="button"
                      onClick={() => prepararConcessao(u)}
                      className="qb-btn-ghost min-h-10 flex-1 px-3 text-xs lg:flex-none"
                      aria-label={`Conceder acesso a ${u.nome}`}
                    >
                      <Gift className="h-3.5 w-3.5" aria-hidden="true" />
                      Conceder
                    </button>
                    {u.liberaPro ? (
                      <button
                        type="button"
                        onClick={() => void revogar(u)}
                        disabled={enviando}
                        className="inline-flex min-h-10 flex-1 items-center justify-center gap-1 rounded-xl border border-err-200 px-3 text-xs font-semibold text-err-700 transition hover:bg-err-50 disabled:opacity-40 lg:flex-none"
                        aria-label={`Revogar acesso de ${u.nome}`}
                      >
                        <Ban className="h-3.5 w-3.5" aria-hidden="true" />
                        Revogar
                      </button>
                    ) : null}
                  </div>
                </li>
              )
            })}
          </ul>
        )}
      </Card>

      <Sheet
        open={editando !== null}
        onClose={() => setEditando(null)}
        title="Ajustar certames"
        description={
          editando
            ? `Exceção manual para ${editando.email}. O acesso passa a valer apenas para os certames marcados.`
            : undefined
        }
        icon={<Tag className="h-5 w-5 text-brand-700" aria-hidden="true" />}
        footer={
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setEditando(null)} className="qb-btn-ghost">
              Cancelar
            </button>
            <button
              type="button"
              onClick={() => void salvarCertames()}
              disabled={enviando}
              className="qb-btn disabled:opacity-50"
            >
              {enviando ? 'Salvando…' : `Salvar (${selecao.length})`}
            </button>
          </div>
        }
      >
        <div className="space-y-1">
          {catalogo.map((c) => {
            const marcado = selecao.includes(c.id)
            return (
              <label
                key={c.id}
                className={`flex min-h-11 cursor-pointer items-center gap-3 rounded-xl border px-3 py-2 text-sm transition ${
                  marcado
                    ? 'border-brand-300 bg-brand-50 text-ink-900'
                    : 'border-ink-200 bg-surface text-ink-700 hover:border-brand-200'
                }`}
              >
                <input
                  type="checkbox"
                  checked={marcado}
                  onChange={() => alternarCertame(c.id)}
                  className="h-4 w-4 accent-brand-600"
                />
                <span className="flex-1 font-medium">{c.id}</span>
                <span className="text-xs text-ink-500">{c.total} questões</span>
              </label>
            )
          })}
          {catalogo.length === 0 ? (
            <p className="p-3 text-sm text-ink-500">Carregando catálogo de certames…</p>
          ) : null}
        </div>
      </Sheet>

      <FunilAdmin />

      <div id="admin-reportes">
        <ReportesAdmin />
      </div>

      <div id="admin-denuncias">
        <DenunciasComentariosAdmin />
      </div>

      <QuestoesAdmin />

      <EditaisAdmin />
    </div>
  )
}
