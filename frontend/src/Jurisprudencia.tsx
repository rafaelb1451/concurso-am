import { Fragment, useEffect, useId, useRef, useState } from 'react'
import { ChevronDown, ExternalLink, Scale, Search } from 'lucide-react'
import {
  api,
  type FiltrosJurisprudencia,
  type Jurisprudencia as ItemJurisprudencia,
  type OpcaoFiltro,
  type PaginaJurisprudencias,
} from './api'
import {
  CLASSES_TOM,
  dataFormatada,
  referenciaJurisprudencia,
  rotuloSituacao,
  rotuloTipo,
} from './jurisprudenciaFormato'
import JurisprudenciaEstudo from './JurisprudenciaEstudo'
import JurisprudenciaVitrine from './JurisprudenciaVitrine'
import { Card, EmptyState, ErrorBanner, LoadingState, PageHeader } from './ui'

export { referenciaJurisprudencia, rotuloSituacao, rotuloTipo }

const TAMANHO = 20
/** Observação mais longa que isso entra recolhível, para não empurrar a lista. */
const OBSERVACAO_LONGA = 280

function contagem(total: number): string {
  return total.toLocaleString('pt-BR')
}

/**
 * Aba Jurisprudência: vitrine de flashcards no topo (clicar abre a tela de estudo do
 * enunciado) e, abaixo, o acervo completo com filtro por tribunal, tipo, matéria e situação, busca no enunciado e
 * link para a fonte oficial de cada enunciado.
 */
export interface EstudoJurisprudencia {
  item: ItemJurisprudencia
  baralho: ItemJurisprudencia[]
}

export default function Jurisprudencia({
  estudoInicial = null,
}: {
  /** Card tocado em outra aba: a tela já abre no enunciado. */
  estudoInicial?: EstudoJurisprudencia | null
} = {}) {
  const [opcoes, setOpcoes] = useState<FiltrosJurisprudencia | null>(null)
  const [opcoesIndisponiveis, setOpcoesIndisponiveis] = useState(false)
  const [tribunal, setTribunal] = useState('')
  const [tipo, setTipo] = useState('')
  const [materia, setMateria] = useState('')
  const [ano, setAno] = useState('')
  const [busca, setBusca] = useState('')
  const [q, setQ] = useState('')
  const [pagina, setPagina] = useState(0)
  const [dados, setDados] = useState<PaginaJurisprudencias | null>(null)
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState<string | null>(null)
  const [tentativa, setTentativa] = useState(0)
  const idBase = useId()
  const [estudo, setEstudo] = useState<EstudoJurisprudencia | null>(null)
  const origem = useRef<{ elemento: HTMLElement | null; scrollY: number }>({ elemento: null, scrollY: 0 })
  const estudando = estudo !== null

  // A tela de estudo é uma entrada no histórico: o "voltar" do navegador fecha o card.
  function abrirEstudo(item: ItemJurisprudencia, baralho: ItemJurisprudencia[]) {
    origem.current = { elemento: document.activeElement as HTMLElement | null, scrollY: window.scrollY }
    window.history.pushState({ t: 'aba', a: 'jurisprudencia', estudo: true }, '')
    setEstudo({ item, baralho })
  }

  const abriuInicial = useRef<EstudoJurisprudencia | null>(null)
  useEffect(() => {
    if (!estudoInicial || abriuInicial.current === estudoInicial) return
    abriuInicial.current = estudoInicial
    abrirEstudo(estudoInicial.item, estudoInicial.baralho)
    window.scrollTo({ top: 0 })
  }, [estudoInicial])

  useEffect(() => {
    if (!estudando) return
    function aoVoltar(evento: PopStateEvent) {
      if (!(evento.state as { estudo?: boolean } | null)?.estudo) setEstudo(null)
    }
    window.addEventListener('popstate', aoVoltar)
    return () => window.removeEventListener('popstate', aoVoltar)
  }, [estudando])

  // Na volta, a pessoa cai no mesmo ponto da página e no card que abriu.
  const estudava = useRef(false)
  useEffect(() => {
    if (estudava.current && !estudando) {
      origem.current.elemento?.focus({ preventScroll: true })
      if (window.scrollY !== origem.current.scrollY) window.scrollTo({ top: origem.current.scrollY })
    }
    estudava.current = estudando
  }, [estudando])

  useEffect(() => {
    let ativo = true
    api
      .filtrosJurisprudencia()
      .then((f) => ativo && setOpcoes(f))
      .catch(() => ativo && setOpcoesIndisponiveis(true))
    return () => {
      ativo = false
    }
  }, [])

  // Busca com debounce: só consulta quando a pessoa para de digitar.
  useEffect(() => {
    // Sem mudança no termo não há o que fazer (senão o timer da montagem voltava à página 1).
    if (busca.trim() === q) return
    const timer = window.setTimeout(() => {
      setQ(busca.trim())
      setPagina(0)
    }, 400)
    return () => window.clearTimeout(timer)
  }, [busca, q])

  useEffect(() => {
    let ativo = true
    setCarregando(true)
    setErro(null)
    api
      .jurisprudencias({
        tribunal: tribunal || undefined,
        tipo: tipo || undefined,
        materia: materia || undefined,
        ano: ano ? Number(ano) : undefined,
        q: q || undefined,
        pagina,
        tamanho: TAMANHO,
      })
      .then((d) => ativo && setDados(d))
      .catch((e: unknown) => {
        if (ativo) setErro(e instanceof Error ? e.message : 'Não foi possível carregar a jurisprudência.')
      })
      .finally(() => ativo && setCarregando(false))
    return () => {
      ativo = false
    }
  }, [tribunal, tipo, materia, ano, q, pagina, tentativa])

  const filtrando = Boolean(tribunal || tipo || materia || ano || q)

  function limparFiltros() {
    setTribunal('')
    setTipo('')
    setMateria('')
    setAno('')
    setBusca('')
    setQ('')
    setPagina(0)
  }

  const totalPaginas = dados
    ? Math.max(1, dados.totalPaginas || Math.ceil(dados.total / TAMANHO))
    : 1

  return (
    <>
      {estudo ? (
        <JurisprudenciaEstudo
          item={estudo.item}
          baralho={estudo.baralho}
          onTrocar={(item, baralho) => setEstudo({ item, baralho })}
          onVoltar={() => window.history.back()}
        />
      ) : null}
      {/* Continua montado durante o estudo: filtros, página e posição da vitrine não se perdem. */}
      <div className="space-y-5" hidden={estudando}>
      <PageHeader
        eyebrow="Jurisprudência"
        title="Súmulas e teses dos tribunais superiores"
        description="Só o que está vigente e é mais cobrado em concursos: súmulas e súmulas vinculantes do STF, STJ, TST, TSE e STM e as teses de repercussão geral e de recursos repetitivos dos assuntos de maior incidência. Toque num card para estudar o enunciado."
      />

      <JurisprudenciaVitrine ativa={!estudando} onAbrir={abrirEstudo} />

      <div className="pt-3">
        <h2 className="qb-section-title">Acervo completo</h2>
        <p className="mt-1 text-sm text-ink-600">
          Busque, filtre e percorra todos os enunciados, organizados por ano de aprovação.
        </p>
      </div>

      <Card padded>
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <div className="sm:col-span-2 lg:col-span-4">
            <label htmlFor={`${idBase}-busca`} className="qb-label">
              Buscar no enunciado
            </label>
            <div className="relative">
              <Search
                className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-ink-400"
                aria-hidden="true"
              />
              <input
                id={`${idBase}-busca`}
                type="search"
                value={busca}
                onChange={(e) => setBusca(e.target.value)}
                placeholder="Ex.: algemas, presunção de inocência, dano moral"
                className="qb-input pl-9"
                autoComplete="off"
              />
            </div>
          </div>

          <FiltroSelect
            id={`${idBase}-tribunal`}
            rotulo="Tribunal"
            valor={tribunal}
            opcoes={opcoes?.tribunais ?? []}
            rotuloTodos="Todos"
            onChange={(valor) => {
              setTribunal(valor)
              setPagina(0)
            }}
          />
          <FiltroSelect
            id={`${idBase}-tipo`}
            rotulo="Tipo"
            valor={tipo}
            opcoes={opcoes?.tipos ?? []}
            rotuloTodos="Todos"
            rotuloOpcao={rotuloTipo}
            onChange={(valor) => {
              setTipo(valor)
              setPagina(0)
            }}
          />
          <FiltroSelect
            id={`${idBase}-materia`}
            rotulo="Matéria"
            valor={materia}
            opcoes={opcoes?.materias ?? []}
            rotuloTodos="Todas"
            onChange={(valor) => {
              setMateria(valor)
              setPagina(0)
            }}
          />
          <FiltroSelect
            id={`${idBase}-ano`}
            rotulo="Ano"
            valor={ano}
            opcoes={opcoes?.anos ?? []}
            rotuloTodos="Todos"
            onChange={(valor) => {
              setAno(valor)
              setPagina(0)
            }}
          />
        </div>

        <div className="mt-3 flex flex-wrap items-center gap-3">
          {opcoes ? (
            <p className="text-xs text-ink-500">
              {contagem(opcoes.total)} {opcoes.total === 1 ? 'enunciado' : 'enunciados'} na base.
            </p>
          ) : null}
          {opcoesIndisponiveis ? (
            <p className="text-xs text-ink-500">
              Não foi possível carregar as opções de filtro; a busca continua disponível.
            </p>
          ) : null}
          {filtrando ? (
            <button type="button" className="qb-link ml-auto text-sm" onClick={limparFiltros}>
              Limpar filtros
            </button>
          ) : null}
        </div>
      </Card>

      {erro ? <ErrorBanner onRetry={() => setTentativa((t) => t + 1)}>{erro}</ErrorBanner> : null}
      {!dados && !erro ? <LoadingState label="Carregando a jurisprudência…" /> : null}

      {dados && dados.total === 0 && !erro ? (
        <EmptyState
          icon={Scale}
          title="Nenhum enunciado encontrado"
          description={
            filtrando
              ? 'Nada bate com esses filtros. Tente afrouxar a busca ou limpar os filtros.'
              : 'Ainda não há enunciados publicados nesta área.'
          }
          action={
            filtrando ? (
              <button type="button" className="qb-btn" onClick={limparFiltros}>
                Limpar filtros
              </button>
            ) : undefined
          }
        />
      ) : null}

      {dados && dados.itens.length > 0 ? (
        <>
          <p className="text-sm text-ink-600" aria-live="polite">
            {contagem(dados.total)} {dados.total === 1 ? 'enunciado' : 'enunciados'}
            {carregando ? ' · atualizando…' : ''}
          </p>
          <ul className="space-y-3" aria-busy={carregando}>
            {dados.itens.map((item, i) => (
              <Fragment key={item.id}>
                {i === 0 || item.ano !== dados.itens[i - 1].ano ? (
                  <li className="list-none pt-2 text-lg font-extrabold text-brand-800">
                    {item.ano ?? 'Sem data'}
                  </li>
                ) : null}
                <Item item={item} onEstudar={() => abrirEstudo(item, dados.itens)} />
              </Fragment>
            ))}
          </ul>
          {totalPaginas > 1 ? (
            <nav className="flex items-center justify-between" aria-label="Páginas">
              <button
                type="button"
                className="qb-btn-ghost"
                disabled={pagina === 0 || carregando}
                onClick={() => setPagina((p) => p - 1)}
              >
                Anterior
              </button>
              <span className="text-sm text-ink-600">
                Página {pagina + 1} de {contagem(totalPaginas)}
              </span>
              <button
                type="button"
                className="qb-btn-ghost"
                disabled={pagina + 1 >= totalPaginas || carregando}
                onClick={() => setPagina((p) => p + 1)}
              >
                Próxima
              </button>
            </nav>
          ) : null}
        </>
      ) : null}
      </div>
    </>
  )
}

function FiltroSelect({
  id,
  rotulo,
  valor,
  opcoes,
  rotuloTodos,
  rotuloOpcao = (valorOpcao: string) => valorOpcao,
  onChange,
}: {
  id: string
  rotulo: string
  valor: string
  opcoes: OpcaoFiltro[]
  rotuloTodos: string
  rotuloOpcao?: (valor: string) => string
  onChange: (valor: string) => void
}) {
  return (
    <div>
      <label htmlFor={id} className="qb-label">
        {rotulo}
      </label>
      <select id={id} className="qb-select" value={valor} onChange={(e) => onChange(e.target.value)}>
        <option value="">{rotuloTodos}</option>
        {opcoes.map((opcao) => (
          <option key={opcao.valor} value={opcao.valor}>
            {rotuloOpcao(opcao.valor)} ({contagem(opcao.total)})
          </option>
        ))}
      </select>
    </div>
  )
}

function Item({ item, onEstudar }: { item: ItemJurisprudencia; onEstudar: () => void }) {
  const situacao = rotuloSituacao(item.situacao)
  const data = dataFormatada(item.dataAprovacaoPublicacao)
  const observacoes = item.observacoes?.trim()

  return (
    <li className="qb-card p-4 sm:p-5">
      <div className="flex flex-wrap items-center gap-2">
        <h2 className="text-base font-bold text-ink-900">{referenciaJurisprudencia(item)}</h2>
        {situacao ? (
          <span className={`qb-chip ${CLASSES_TOM[situacao.tom]}`}>{situacao.rotulo}</span>
        ) : null}
      </div>

      {item.materia || data ? (
        <p className="mt-1 text-xs font-semibold text-ink-500">
          {item.materia}
          {item.materia && data ? ' · ' : ''}
          {data ? `Aprovação/publicação: ${data}` : ''}
        </p>
      ) : null}

      <p className="mt-3 whitespace-pre-line border-l-2 border-accent-400 pl-3 text-[15px] leading-relaxed text-ink-900">
        {item.enunciado}
      </p>

      {observacoes ? (
        observacoes.length > OBSERVACAO_LONGA ? (
          <details className="group mt-3">
            <summary className="qb-link inline-flex min-h-11 cursor-pointer list-none items-center gap-1 text-sm [&::-webkit-details-marker]:hidden">
              <ChevronDown
                className="h-4 w-4 transition group-open:rotate-180"
                aria-hidden="true"
              />
              Observações
            </summary>
            <p className="whitespace-pre-line rounded-lg bg-ink-50 p-3 text-sm leading-relaxed text-ink-800">
              {observacoes}
            </p>
          </details>
        ) : (
          <div className="mt-3 rounded-lg bg-ink-50 p-3">
            <p className="mb-1 text-xs font-semibold text-ink-500">Observações</p>
            <p className="whitespace-pre-line text-sm leading-relaxed text-ink-800">{observacoes}</p>
          </div>
        )
      ) : null}

      <p className="mt-3 flex flex-wrap items-center gap-x-5">
        <button type="button" className="qb-link inline-flex min-h-11 items-center text-sm" onClick={onEstudar}>
          Estudar
        </button>
        {item.fonteUrl ? (
          <a
            href={item.fonteUrl}
            target="_blank"
            rel="noreferrer"
            className="qb-link inline-flex min-h-11 items-center gap-1.5 text-sm"
          >
            Fonte oficial
            <ExternalLink className="h-3.5 w-3.5" aria-hidden="true" />
          </a>
        ) : null}
      </p>
    </li>
  )
}
