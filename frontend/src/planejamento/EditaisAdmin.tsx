import { useEffect, useState, type FormEvent } from 'react'
import { api, type EditalAdminDados, type EditalResumo, type SituacaoEdital } from '../api'
import { Card, ErrorBanner, LoadingState, SuccessBanner } from '../ui'
import { SITUACOES } from './rotulos'

/**
 * Manutenção dos dados operacionais dos editais (situação, inscrições, prova, vagas, link). É daqui
 * que sai a lista de "inscrições abertas": o seed nunca inventa datas.
 */
export default function EditaisAdmin() {
  const [lista, setLista] = useState<EditalResumo[] | null>(null)
  const [certame, setCertame] = useState('')
  const [form, setForm] = useState<EditalAdminDados | null>(null)
  const [erro, setErro] = useState<string | null>(null)
  const [ok, setOk] = useState<string | null>(null)
  const [salvando, setSalvando] = useState(false)

  useEffect(() => {
    api
      .editais()
      .then(setLista)
      .catch((e: unknown) => setErro(e instanceof Error ? e.message : 'Falha ao carregar os editais.'))
  }, [])

  function escolher(c: string) {
    setCertame(c)
    setOk(null)
    const e = lista?.find((x) => x.certame === c)
    setForm(
      e
        ? {
            situacao: e.situacao,
            inscricoesInicio: e.inscricoesInicio,
            inscricoesFim: e.inscricoesFim,
            dataProva: e.dataProva,
            vagas: e.vagas,
            remuneracao: e.remuneracao,
            linkOficial: e.linkOficial,
          }
        : null,
    )
  }

  async function salvar(ev: FormEvent) {
    ev.preventDefault()
    if (!form) return
    setSalvando(true)
    setErro(null)
    try {
      const r = await api.adminAtualizarEdital(certame, form)
      setLista((l) => l?.map((x) => (x.certame === certame ? r : x)) ?? l)
      setOk(`Edital ${certame} atualizado.`)
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível salvar.')
    } finally {
      setSalvando(false)
    }
  }

  const campo = (k: keyof EditalAdminDados, v: string) =>
    setForm((f) => (f ? { ...f, [k]: k === 'vagas' ? (v === '' ? null : Number(v)) : v || null } : f))

  return (
    <Card padded>
      <h2 className="qb-section-title">Editais: situação e datas</h2>
      <p className="qb-hint">Só marque “Inscrições abertas” depois de conferir o edital oficial.</p>
      {!lista && !erro ? <LoadingState label="Carregando editais…" lines={2} /> : null}
      {erro ? <ErrorBanner className="mt-3">{erro}</ErrorBanner> : null}
      {lista ? (
        <label className="mt-3 block">
          <span className="qb-label">Edital</span>
          <select className="qb-select" value={certame} onChange={(e) => escolher(e.target.value)}>
            <option value="">Escolha…</option>
            {lista.map((e) => (
              <option key={e.certame} value={e.certame}>
                {e.certame} — {SITUACOES[e.situacao]}
              </option>
            ))}
          </select>
        </label>
      ) : null}
      {form ? (
        <form onSubmit={(e) => void salvar(e)} className="mt-4 grid gap-3 sm:grid-cols-2">
          <label className="block">
            <span className="qb-label">Situação</span>
            <select className="qb-select" value={form.situacao} onChange={(e) => campo('situacao', e.target.value as SituacaoEdital)}>
              {Object.entries(SITUACOES).map(([v, r]) => (
                <option key={v} value={v}>{r}</option>
              ))}
            </select>
          </label>
          <label className="block">
            <span className="qb-label">Vagas</span>
            <input type="number" min={0} className="qb-input" value={form.vagas ?? ''} onChange={(e) => campo('vagas', e.target.value)} />
          </label>
          <label className="block">
            <span className="qb-label">Início das inscrições</span>
            <input type="date" className="qb-input" value={form.inscricoesInicio ?? ''} onChange={(e) => campo('inscricoesInicio', e.target.value)} />
          </label>
          <label className="block">
            <span className="qb-label">Fim das inscrições</span>
            <input type="date" className="qb-input" value={form.inscricoesFim ?? ''} onChange={(e) => campo('inscricoesFim', e.target.value)} />
          </label>
          <label className="block">
            <span className="qb-label">Data da prova</span>
            <input type="date" className="qb-input" value={form.dataProva ?? ''} onChange={(e) => campo('dataProva', e.target.value)} />
          </label>
          <label className="block">
            <span className="qb-label">Remuneração</span>
            <input className="qb-input" maxLength={80} value={form.remuneracao ?? ''} onChange={(e) => campo('remuneracao', e.target.value)} />
          </label>
          <label className="block sm:col-span-2">
            <span className="qb-label">Link do edital oficial (https)</span>
            <input type="url" className="qb-input" maxLength={300} value={form.linkOficial ?? ''} onChange={(e) => campo('linkOficial', e.target.value)} />
          </label>
          <div className="sm:col-span-2">
            <button type="submit" className="qb-btn" disabled={salvando}>
              Salvar edital
            </button>
          </div>
          {ok ? <SuccessBanner className="sm:col-span-2">{ok}</SuccessBanner> : null}
        </form>
      ) : null}
    </Card>
  )
}
