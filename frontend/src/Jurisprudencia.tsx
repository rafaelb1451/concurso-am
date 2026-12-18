import { Fragment, useEffect, useId, useState } from 'react'
import { ChevronDown, ExternalLink, Scale, Search } from 'lucide-react'
import {
  api,
  type FiltrosJurisprudencia,
  type Jurisprudencia as ItemJurisprudencia,
  type OpcaoFiltro,
  type PaginaJurisprudencias,
} from './api'
import { Card, EmptyState, ErrorBanner, LoadingState, PageHeader } from './ui'

const TAMANHO = 20
/** Observação mais longa que isso entra recolhível, para não empurrar a lista. */
const OBSERVACAO_LONGA = 280

const ROTULOS_TIPO: Record<string, string> = {
  sumula_vinculante: 'Súmula vinculante',
  sumula: 'Súmula',
  tese_repercussao_geral: 'Tese de repercussão geral',
  tese_repetitivo: 'Tese em recurso repetitivo',
  orientacao_jurisprudencial: 'Orientação jurisprudencial',
  tese_irr: 'Tese de IRR',
}

/** Rótulo amigável do tipo; tipo desconhecido aparece como veio da API. */
export function rotuloTipo(tipo: string): string {
  return ROTULOS_TIPO[tipo] ?? tipo
}

/** "1234" vira "1.234"; o que não é só número (ex.: "SDI-1-123") fica como está. */
function numeroFormatado(numeroTema: string | null): string | null {
  if (!numeroTema) return null
  const limpo = numeroTema.trim()
  if (!limpo) return null
  return /^\d+$/.test(limpo) ? Number(limpo).toLocaleString('pt-BR') : limpo
}

/**
 * Referência legível do enunciado, do jeito que a banca cita:
 * "Súmula Vinculante 14 — STF", "Tema 1.234 — STJ (recurso repetitivo)",
 * "OJ SDI-1 123 — TST" (de numeroTema "SDI-1-123"), "Tema 45 — TST (IRR)".
 */
export function referenciaJurisprudencia(item: ItemJurisprudencia): string {
  const numero = numeroFormatado(item.numeroTema)
  const comNumero = (base: string) => (numero ? `${base} ${numero}` : base)
  let base: string
  let sufixo = ''
  switch (item.tipo) {
    case 'sumula_vinculante':
      base = comNumero('Súmula Vinculante')
      break
    case 'sumula':
      base = comNumero('Súmula')
      break
    case 'tese_repercussao_geral':
      base = comNumero('Tema')
      sufixo = ' (repercussão geral)'
      break
    case 'tese_repetitivo':
      base = comNumero('Tema')
      sufixo = ' (recurso repetitivo)'
      break
    case 'tese_irr':
      base = comNumero('Tema')
      sufixo = ' (IRR)'
      break
    case 'orientacao_jurisprudencial': {
      // numeroTema vem como "SDI-1-123": órgão julgador + número da OJ.
      const partes = item.numeroTema?.trim().match(/^(.+)-(\d+)$/)
      base = partes
        ? `OJ ${partes[1]} ${Number(partes[2]).toLocaleString('pt-BR')}`
        : comNumero('OJ')
      break
    }
    default:
      base = comNumero(item.tipo)
  }
  return item.tribunal ? `${base} — ${item.tribunal}${sufixo}` : `${base}${sufixo}`
}

type TomSituacao = 'positivo' | 'negativo' | 'atencao' | 'neutro'

const CLASSES_TOM: Record<TomSituacao, string> = {
  positivo: 'bg-ok-50 text-ok-700 ring-1 ring-inset ring-ok-200',
  negativo: 'bg-err-50 text-err-700 ring-1 ring-inset ring-err-200',
  atencao: 'bg-accent-100 text-accent-800 ring-1 ring-inset ring-accent-200',
  neutro: 'bg-ink-100 text-ink-700 ring-1 ring-inset ring-ink-200',
}

/**
 * Rótulo amigável da situação, sem inventar: valor não mapeado aparece como
 * veio da fonte. `null` quando não há situação para mostrar.
 */
export function rotuloSituacao(situacao: string | null): { rotulo: string; tom: TomSituacao } | null {
  const valor = situacao?.trim()
  if (!valor) return null
  const chave = valor.toLowerCase()
  switch (chave) {
    case 'vigente':
      return { rotulo: 'Vigente', tom: 'positivo' }
    case 'tese_firmada':
      return { rotulo: 'Tese firmada', tom: 'positivo' }
    case 'cancelada':
      return { rotulo: 'Cancelada', tom: 'negativo' }
    case 'revogada':
      return { rotulo: 'Revogada', tom: 'negativo' }
    case 'superada':
    case 'tese_superada':
      return { rotulo: 'Superada', tom: 'negativo' }
    case 'alterada':
      return { rotulo: 'Alterada', tom: 'atencao' }
    case 'tese_firmada_aguardando_publicacao':
      return { rotulo: 'Tese firmada (aguarda publicação)', tom: 'atencao' }
    case 'desafetado_sem_tese':
      return { rotulo: 'Desafetado, sem tese', tom: 'neutro' }
    case 'pendente de publicação':
      return { rotulo: 'Pendente de publicação', tom: 'atencao' }
    case 'revisada':
      return { rotulo: 'Revisada', tom: 'atencao' }
    case 'pendente_questao_juridica':
      return { rotulo: 'Pendente', tom: 'atencao' }
    default:
      break
  }
  // Temas do STF: "Há; Trânsito em Julgado" / "Não há (questão infraconstitucional); …".
  if (chave.endsWith('cancelado')) return { rotulo: 'Cancelado', tom: 'negativo' }
  if (chave.startsWith('não há')) return { rotulo: 'Sem repercussão geral', tom: 'neutro' }
  if (chave.startsWith('há')) return { rotulo: 'Com repercussão geral', tom: 'positivo' }
  return { rotulo: valor, tom: 'neutro' }
}

function dataFormatada(valor: string | null): string | null {
  if (!valor) return null
  // Data pura (AAAA-MM-DD) é montada no fuso local para não voltar um dia.
  const partes = valor.match(/^(\d{4})-(\d{2})-(\d{2})/)
  const data = partes
    ? new Date(Number(partes[1]), Number(partes[2]) - 1, Number(partes[3]))
    : new Date(valor)
  if (Number.isNaN(data.getTime())) return valor
  return data.toLocaleDateString('pt-BR', { day: '2-digit', month: '2-digit', year: 'numeric' })
}

function contagem(total: number): string {
  return total.toLocaleString('pt-BR')
}

/**
 * Aba Jurisprudência: súmulas, teses e orientações dos tribunais superiores,
 * com filtro por tribunal, tipo, matéria e situação, busca no enunciado e
 * link para a fonte oficial de cada enunciado.
 */
export default function Jurisprudencia() {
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
    const timer = window.setTimeout(() => {
      setQ(busca.trim())
      setPagina(0)
    }, 400)
    return () => window.clearTimeout(timer)
  }, [busca])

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
    <div className="space-y-5">
      <PageHeader
        eyebrow="Jurisprudência"
        title="Súmulas e teses dos tribunais superiores"
        description="Só o que está vigente e é mais cobrado em concursos: súmulas e súmulas vinculantes do STF, STJ, TST, TSE e STM e as teses de repercussão geral e de recursos repetitivos dos assuntos de maior incidência. Organizado por ano de aprovação, com link para a fonte oficial."
      />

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
                <Item item={item} />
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

function Item({ item }: { item: ItemJurisprudencia }) {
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

      {item.fonteUrl ? (
        <p className="mt-3">
          <a
            href={item.fonteUrl}
            target="_blank"
            rel="noreferrer"
            className="qb-link inline-flex min-h-11 items-center gap-1.5 text-sm"
          >
            Fonte oficial
            <ExternalLink className="h-3.5 w-3.5" aria-hidden="true" />
          </a>
        </p>
      ) : null}
    </li>
  )
}
