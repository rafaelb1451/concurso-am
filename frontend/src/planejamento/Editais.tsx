import { useCallback, useEffect, useState } from 'react'
import { ArrowLeft, BookOpenCheck, CalendarDays, Download, ExternalLink, FileSearch, LoaderCircle, Search } from 'lucide-react'
import {
  api,
  type EditalDetalhe,
  type EditalResumo,
  type FiltroEditais,
  type MaterialLink,
  type PlanoEstudo,
  type StatusTopico,
  type TopicoEdital,
} from '../api'
import { Card, EmptyState, ErrorBanner, InfoBanner, LoadingState, PageHeader, ProgressBar, SuccessBanner } from '../ui'
import PlanoForm from './PlanoForm'
import { AREAS, ESCOLARIDADES, SITUACOES, STATUS_TOPICO, UFS, dataBr } from './rotulos'

const PROXIMO_STATUS: Record<StatusTopico, StatusTopico> = {
  NAO_INICIADO: 'ESTUDANDO',
  ESTUDANDO: 'ESTUDADO',
  ESTUDADO: 'NAO_INICIADO',
}

function ChipSituacao({ edital }: { edital: EditalResumo }) {
  const aberto = edital.situacao === 'ABERTO'
  return (
    <span className={`qb-chip ${aberto ? 'bg-accent-100 text-accent-900' : 'bg-ink-100 text-ink-700'}`}>
      {SITUACOES[edital.situacao]}
      {aberto && edital.diasParaFimInscricao !== null
        ? ` · ${edital.diasParaFimInscricao === 0 ? 'último dia' : `faltam ${edital.diasParaFimInscricao} dias`}`
        : ''}
    </span>
  )
}

/** Central de editais: catálogo com filtros e o edital verticalizado com o progresso do aluno. */
export default function Editais({
  certameInicial,
  onPraticar,
  onPlanoSalvo,
}: {
  certameInicial?: string | null
  onPraticar: (certame: string, materia: string, assunto: string) => void
  onPlanoSalvo: () => void
}) {
  const [selecionado, setSelecionado] = useState<string | null>(certameInicial ?? null)

  useEffect(() => {
    if (certameInicial) setSelecionado(certameInicial)
  }, [certameInicial])

  return selecionado ? (
    <EditalVerticalizado
      certame={selecionado}
      onVoltar={() => setSelecionado(null)}
      onPraticar={onPraticar}
      onPlanoSalvo={onPlanoSalvo}
    />
  ) : (
    <Catalogo onAbrir={setSelecionado} />
  )
}

function Catalogo({ onAbrir }: { onAbrir: (certame: string) => void }) {
  const [filtro, setFiltro] = useState<FiltroEditais>({})
  const [busca, setBusca] = useState('')
  const [lista, setLista] = useState<EditalResumo[] | null>(null)
  const [erro, setErro] = useState<string | null>(null)

  const carregar = useCallback(() => {
    let ativo = true
    setErro(null)
    api
      .editais(filtro)
      .then((r) => ativo && setLista(r))
      .catch((e: unknown) => ativo && setErro(e instanceof Error ? e.message : 'Falha ao carregar os editais.'))
    return () => {
      ativo = false
    }
  }, [filtro])

  useEffect(() => carregar(), [carregar])

  // a busca textual espera o aluno parar de digitar
  useEffect(() => {
    const t = window.setTimeout(() => setFiltro((f) => ({ ...f, busca: busca.trim() || undefined })), 300)
    return () => window.clearTimeout(t)
  }, [busca])

  function campo(chave: keyof FiltroEditais, valor: string) {
    setFiltro((f) => ({ ...f, [chave]: valor || undefined }))
  }

  return (
    <div className="space-y-5">
      <PageHeader
        eyebrow="Editais"
        title="Escolha o seu concurso"
        description="Veja cada edital tópico a tópico, marque o que já estudou e gere um cronograma que cobre todo o conteúdo."
      />

      <Card padded>
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
          <label className="block lg:col-span-2">
            <span className="qb-label">Buscar</span>
            <span className="relative block">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-ink-400" aria-hidden="true" />
              <input
                className="qb-input pl-9"
                value={busca}
                onChange={(e) => setBusca(e.target.value)}
                placeholder="Órgão, cargo, sigla ou banca"
                maxLength={80}
              />
            </span>
          </label>
          <label className="block">
            <span className="qb-label">Área</span>
            <select className="qb-select" value={filtro.area ?? ''} onChange={(e) => campo('area', e.target.value)}>
              <option value="">Todas</option>
              {Object.entries(AREAS).map(([v, r]) => (
                <option key={v} value={v}>{r}</option>
              ))}
            </select>
          </label>
          <label className="block">
            <span className="qb-label">Estado</span>
            <select className="qb-select" value={filtro.uf ?? ''} onChange={(e) => campo('uf', e.target.value)}>
              <option value="">Todos</option>
              {UFS.map((uf) => (
                <option key={uf} value={uf}>{uf === 'BR' ? 'Federal' : uf}</option>
              ))}
            </select>
          </label>
          <label className="block">
            <span className="qb-label">Situação</span>
            <select className="qb-select" value={filtro.situacao ?? ''} onChange={(e) => campo('situacao', e.target.value)}>
              <option value="">Todas</option>
              {Object.entries(SITUACOES).map(([v, r]) => (
                <option key={v} value={v}>{r}</option>
              ))}
            </select>
          </label>
          <label className="block sm:col-span-2 lg:col-span-1">
            <span className="qb-label">Escolaridade</span>
            <select className="qb-select" value={filtro.escolaridade ?? ''} onChange={(e) => campo('escolaridade', e.target.value)}>
              <option value="">Todas</option>
              <option value="MEDIO">Nível médio</option>
              <option value="SUPERIOR">Nível superior</option>
            </select>
          </label>
        </div>
      </Card>

      {erro ? <ErrorBanner onRetry={carregar}>{erro}</ErrorBanner> : null}
      {lista === null && !erro ? <LoadingState label="Carregando editais…" /> : null}
      {lista && lista.length === 0 ? (
        <EmptyState icon={FileSearch} title="Nenhum edital com esses filtros" description="Tire um filtro para ver mais concursos." />
      ) : null}

      {lista && lista.length > 0 ? (
        <ul className="grid gap-3 md:grid-cols-2">
          {lista.map((e) => (
            <li key={e.certame}>
              <button
                type="button"
                onClick={() => onAbrir(e.certame)}
                className="qb-card flex h-full w-full flex-col gap-2 p-4 text-left focus-visible:outline-2 focus-visible:outline-brand-500"
              >
                <span className="flex flex-wrap items-center gap-2">
                  <ChipSituacao edital={e} />
                  <span className="text-xs font-semibold text-ink-500">
                    {AREAS[e.area]} · {e.uf ?? 'Federal'}{e.banca ? ` · ${e.banca}` : ''}
                  </span>
                </span>
                <span className="text-base font-bold leading-snug text-ink-900">{e.orgao}</span>
                <span className="text-sm text-ink-600">{e.cargo}</span>
                <span className="mt-auto flex flex-wrap gap-x-4 gap-y-1 pt-1 text-xs text-ink-500">
                  <span>{e.materias} matérias · {e.topicos} tópicos</span>
                  <span>{ESCOLARIDADES[e.escolaridade]}</span>
                  {e.inscricoesFim ? <span>Inscrições até {dataBr(e.inscricoesFim)}</span> : null}
                  {e.dataProva ? <span>Prova em {dataBr(e.dataProva)}</span> : null}
                </span>
              </button>
            </li>
          ))}
        </ul>
      ) : null}
    </div>
  )
}

async function baixarMaterial(m: MaterialLink) {
  const blob = await api.materialPdf(m.slug)
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `${m.slug}.pdf`
  link.rel = 'noopener'
  document.body.appendChild(link)
  link.click()
  link.remove()
  window.setTimeout(() => URL.revokeObjectURL(url), 0)
}

function BotaoMaterial({ material, onErro }: { material: MaterialLink; onErro: (m: string) => void }) {
  const [baixando, setBaixando] = useState(false)
  return (
    <button
      type="button"
      className="qb-link inline-flex min-h-9 items-center gap-1 text-xs"
      disabled={baixando}
      onClick={() => {
        setBaixando(true)
        baixarMaterial(material)
          .catch((e: unknown) => onErro(e instanceof Error ? e.message : 'Não foi possível baixar o PDF.'))
          .finally(() => setBaixando(false))
      }}
    >
      {baixando ? <LoaderCircle className="h-3.5 w-3.5 animate-spin" aria-hidden="true" /> : <Download className="h-3.5 w-3.5" aria-hidden="true" />}
      {material.titulo}
    </button>
  )
}

function EditalVerticalizado({
  certame,
  onVoltar,
  onPraticar,
  onPlanoSalvo,
}: {
  certame: string
  onVoltar: () => void
  onPraticar: (certame: string, materia: string, assunto: string) => void
  onPlanoSalvo: () => void
}) {
  const [detalhe, setDetalhe] = useState<EditalDetalhe | null>(null)
  const [plano, setPlano] = useState<PlanoEstudo | null>(null)
  const [erro, setErro] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [mostrarPlano, setMostrarPlano] = useState(false)
  const [salvando, setSalvando] = useState<string | null>(null)

  const carregar = useCallback(() => {
    let ativo = true
    setErro(null)
    Promise.all([api.edital(certame), api.planoEstudo()])
      .then(([d, p]) => {
        if (!ativo) return
        setDetalhe(d)
        setPlano(p.plano)
      })
      .catch((e: unknown) => ativo && setErro(e instanceof Error ? e.message : 'Falha ao carregar o edital.'))
    return () => {
      ativo = false
    }
  }, [certame])

  useEffect(() => carregar(), [carregar])

  async function alternar(t: TopicoEdital) {
    const novo = PROXIMO_STATUS[t.status]
    setSalvando(t.chave)
    setAviso(null)
    try {
      const r = await api.marcarTopico(certame, t.chave, novo)
      setDetalhe((d) => (d ? atualizarTopico(d, t.chave, r.status, r.estudadoEm) : d))
      if (r.revisoesAgendadas > 0) {
        setAviso(`“${t.nome}” estudado. Revisões agendadas para amanhã, daqui a 7 e a 30 dias.`)
      }
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível salvar.')
    } finally {
      setSalvando(null)
    }
  }

  if (erro && !detalhe) return <ErrorBanner onRetry={carregar}>{erro}</ErrorBanner>
  if (!detalhe) return <LoadingState label="Montando o edital verticalizado…" lines={6} />

  const e = detalhe.edital
  return (
    <div className="space-y-5">
      <button type="button" onClick={onVoltar} className="qb-link inline-flex min-h-11 items-center gap-1.5 text-sm">
        <ArrowLeft className="h-4 w-4" aria-hidden="true" /> Todos os editais
      </button>

      <PageHeader
        eyebrow={`${AREAS[e.area]} · ${e.uf ?? 'Federal'}${e.banca ? ` · banca ${e.banca}` : ''}`}
        title={e.orgao}
        description={e.cargo}
        actions={
          <button type="button" className="qb-btn" onClick={() => setMostrarPlano((v) => !v)}>
            <CalendarDays className="h-4 w-4" aria-hidden="true" />
            {detalhe.planoAtivo ? 'Ajustar meu plano' : 'Montar meu cronograma'}
          </button>
        }
      />

      <Card padded>
        <div className="flex flex-wrap items-center gap-3">
          <ChipSituacao edital={e} />
          {e.inscricoesInicio || e.inscricoesFim ? (
            <span className="text-sm text-ink-600">
              Inscrições {dataBr(e.inscricoesInicio)} a {dataBr(e.inscricoesFim)}
            </span>
          ) : null}
          {e.dataProva ? <span className="text-sm text-ink-600">Prova em {dataBr(e.dataProva)}</span> : null}
          {e.vagas ? <span className="text-sm text-ink-600">{e.vagas} vagas</span> : null}
          {e.remuneracao ? <span className="text-sm text-ink-600">{e.remuneracao}</span> : null}
          {e.linkOficial ? (
            <a href={e.linkOficial} target="_blank" rel="noopener noreferrer" className="qb-link inline-flex items-center gap-1 text-sm">
              Edital oficial <ExternalLink className="h-3.5 w-3.5" aria-hidden="true" />
            </a>
          ) : null}
        </div>
        {e.situacao === 'A_CONFIRMAR' ? (
          <p className="mt-3 text-sm text-ink-600">
            Ainda não há datas oficiais conferidas para este concurso. O conteúdo abaixo segue as provas
            anteriores da banca e o que o nosso banco de questões cobre do edital.
          </p>
        ) : null}
        <div className="mt-4">
          <div className="flex items-baseline justify-between text-sm">
            <span className="font-semibold text-ink-800">Seu avanço no edital</span>
            <span className="text-ink-600">
              {detalhe.estudados} de {detalhe.totalTopicos} tópicos · <strong className="text-ink-900">{detalhe.percentual}%</strong>
            </span>
          </div>
          <ProgressBar value={detalhe.percentual} label="Avanço no edital" className="mt-2" height="h-2.5" />
        </div>
      </Card>

      {mostrarPlano ? (
        <Card padded>
          <PlanoForm
            certame={certame}
            materias={detalhe.materias}
            planoAtual={plano}
            onCancelar={() => setMostrarPlano(false)}
            onSalvo={(p) => {
              setPlano(p)
              setMostrarPlano(false)
              setDetalhe((d) => (d ? { ...d, planoAtivo: true } : d))
              onPlanoSalvo()
            }}
          />
        </Card>
      ) : null}

      {aviso ? <SuccessBanner>{aviso}</SuccessBanner> : null}
      {erro ? <ErrorBanner>{erro}</ErrorBanner> : null}

      <InfoBanner>
        Clique no marcador de cada tópico para avançar: <strong>não iniciado → estudando → estudado</strong>. Ao
        marcar como estudado, o QB agenda as revisões de 24 horas, 7 dias e 30 dias no seu cronograma.
      </InfoBanner>

      <div className="space-y-3">
        {detalhe.materias.map((m) => (
          <details key={m.materia} className="qb-card group" open={detalhe.materias.length <= 3}>
            <summary className="flex min-h-14 cursor-pointer list-none items-center gap-3 p-4">
              <BookOpenCheck className="h-5 w-5 shrink-0 text-brand-600" aria-hidden="true" />
              <span className="min-w-0 flex-1">
                <span className="block text-sm font-bold text-ink-900">{m.materia}</span>
                <span className="block text-xs text-ink-500">
                  {m.estudados}/{m.totalTopicos} tópicos · peso {m.peso} na prova
                </span>
              </span>
              <span className="w-24 shrink-0 sm:w-40">
                <ProgressBar value={m.percentual} label={`Avanço em ${m.materia}`} />
              </span>
              <span className="w-10 shrink-0 text-right text-sm font-semibold text-ink-800">{m.percentual}%</span>
            </summary>
            <div className="border-t border-ink-100">
              {m.materiais.length > 0 ? (
                <div className="flex flex-wrap items-center gap-x-4 gap-y-1 px-4 pt-3 text-xs text-ink-600">
                  <span className="font-semibold">Material da matéria:</span>
                  {m.materiais.map((mat) => (
                    <BotaoMaterial key={mat.slug} material={mat} onErro={setErro} />
                  ))}
                </div>
              ) : null}
              <ul className="divide-y divide-ink-100">
                {m.topicos.map((t) => (
                  <li key={t.chave} className="flex flex-col gap-2 px-4 py-3 sm:flex-row sm:items-start">
                    <button
                      type="button"
                      onClick={() => void alternar(t)}
                      disabled={salvando === t.chave}
                      aria-label={`${t.nome}: ${STATUS_TOPICO[t.status]}. Mudar para ${STATUS_TOPICO[PROXIMO_STATUS[t.status]]}`}
                      className={`inline-flex min-h-9 w-32 shrink-0 items-center justify-center gap-1.5 rounded-lg border px-2 text-xs font-semibold ${
                        t.status === 'ESTUDADO'
                          ? 'border-brand-700 bg-brand-700 text-white'
                          : t.status === 'ESTUDANDO'
                            ? 'border-accent-500 bg-accent-100 text-accent-900'
                            : 'border-ink-300 text-ink-600 hover:bg-ink-50'
                      }`}
                    >
                      {salvando === t.chave ? <LoaderCircle className="h-3.5 w-3.5 animate-spin" aria-hidden="true" /> : null}
                      {STATUS_TOPICO[t.status]}
                    </button>
                    <div className="min-w-0 flex-1">
                      <p className="text-sm font-medium text-ink-900">{t.nome}</p>
                      <p className="mt-0.5 flex flex-wrap gap-x-3 text-xs text-ink-500">
                        <span>{t.questoes} questões no banco</span>
                        {t.respondidas ? (
                          <span>
                            Você: {t.acertos}/{t.respondidas} ({Math.round(((t.acertos ?? 0) * 100) / t.respondidas)}%)
                          </span>
                        ) : null}
                        {t.estudadoEm ? <span>Estudado em {dataBr(t.estudadoEm)}</span> : null}
                        {t.proximaRevisao ? <span>Próxima revisão: {dataBr(t.proximaRevisao)}</span> : null}
                      </p>
                      {t.materiais.length > 0 ? (
                        <div className="mt-1 flex flex-wrap gap-x-3">
                          {t.materiais.map((mat) => (
                            <BotaoMaterial key={mat.slug} material={mat} onErro={setErro} />
                          ))}
                        </div>
                      ) : null}
                    </div>
                    <button
                      type="button"
                      className="qb-btn-ghost min-h-9 shrink-0 px-3 py-1.5 text-xs"
                      onClick={() => onPraticar(certame, m.materia, t.assunto ?? '')}
                    >
                      Praticar questões
                    </button>
                  </li>
                ))}
              </ul>
            </div>
          </details>
        ))}
      </div>
    </div>
  )
}

function atualizarTopico(d: EditalDetalhe, chave: string, status: StatusTopico, estudadoEm: string | null): EditalDetalhe {
  let estudados = 0
  const materias = d.materias.map((m) => {
    const topicos = m.topicos.map((t) => (t.chave === chave ? { ...t, status, estudadoEm } : t))
    const feitos = topicos.filter((t) => t.status === 'ESTUDADO').length
    estudados += feitos
    return { ...m, topicos, estudados: feitos, percentual: Math.round((feitos * 100) / Math.max(1, m.totalTopicos)) }
  })
  return { ...d, materias, estudados, percentual: Math.round((estudados * 100) / Math.max(1, d.totalTopicos)) }
}
