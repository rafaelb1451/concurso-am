import { useCallback, useEffect, useState } from 'react'
import AvisoDestaque from './AvisoDestaque'
import { CheckCircle2, ChevronDown, CircleHelp, History, LoaderCircle, RotateCcw, XCircle } from 'lucide-react'
import {
  api,
  type Concurso,
  type DetalheRevisao,
  type FiltroRevisao,
  type ItemRevisao,
  type PaginaRevisao,
  type Question,
  type StatusRevisao,
} from './api'
import { Card, EmptyState, ErrorBanner, LoadingState, PageHeader } from './ui'

const LETRAS = ['A', 'B', 'C', 'D', 'E', 'F']
const TAMANHO = 20

const ABAS: { id: StatusRevisao; rotulo: string; chave: keyof PaginaRevisao['contagens'] }[] = [
  { id: 'ERREI', rotulo: 'Errei', chave: 'errei' },
  { id: 'DUVIDA', rotulo: 'Tive dúvida', chave: 'duvida' },
  { id: 'ERREI_ALGUMA_VEZ', rotulo: 'Já errei alguma vez', chave: 'erreiAlgumaVez' },
  { id: 'ACERTEI', rotulo: 'Acertei', chave: 'acertei' },
  { id: 'TODAS', rotulo: 'Todas', chave: 'todas' },
]

function quando(iso: string | null): string {
  if (!iso) return ''
  const d = new Date(iso)
  return d.toLocaleDateString('pt-BR', { day: '2-digit', month: '2-digit', year: 'numeric' })
}

/**
 * Modo de revisão: o aluno vê as questões que já respondeu separadas pelo resultado da última
 * resposta (errei, acertei) e as que marcou como dúvida; abre cada uma com a resposta dele, o
 * gabarito e o comentário; e refaz um lote para tentar acertar de novo.
 */
export default function RevisaoQuestoes({
  concursos,
  onRefazer,
}: {
  concursos: Concurso[]
  onRefazer: (questoes: Question[], titulo: string) => void
}) {
  const [status, setStatus] = useState<StatusRevisao>('ERREI')
  const [concurso, setConcurso] = useState('TODOS')
  const [materia, setMateria] = useState('')
  const [pagina, setPagina] = useState(0)
  const [dados, setDados] = useState<PaginaRevisao | null>(null)
  const [erro, setErro] = useState<string | null>(null)
  const [quantidade, setQuantidade] = useState(10)
  const [montando, setMontando] = useState(false)

  const filtro: FiltroRevisao = { status, concurso, materia: materia || undefined }

  const carregar = useCallback(() => {
    let ativo = true
    setErro(null)
    api
      .revisaoQuestoes({ status, concurso, materia: materia || undefined }, pagina, TAMANHO)
      .then((d) => ativo && setDados(d))
      .catch((e: unknown) => ativo && setErro(e instanceof Error ? e.message : 'Falha ao carregar a revisão.'))
    return () => {
      ativo = false
    }
  }, [status, concurso, materia, pagina])

  useEffect(() => carregar(), [carregar])

  async function refazer() {
    setMontando(true)
    setErro(null)
    try {
      const qs = await api.refazerQuestoes(filtro, quantidade)
      if (qs.length === 0) {
        setErro('Nenhuma questão deste filtro pode ser refeita agora (fora de circulação ou fora do seu plano).')
        return
      }
      onRefazer(qs, ABAS.find((a) => a.id === status)?.rotulo ?? 'Revisão')
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível montar a sessão.')
    } finally {
      setMontando(false)
    }
  }

  const certames = concursos.filter((c) => c.id !== 'TODOS')
  const totalPaginas = dados ? Math.max(1, Math.ceil(dados.total / TAMANHO)) : 1

  return (
    <div className="space-y-5">
      <PageHeader
        eyebrow="Revisão"
        title="Revise o que você já respondeu"
        description="Veja onde errou, o que marcou como dúvida e o que já domina. Abra cada questão para ver sua resposta, o gabarito e o comentário, e refaça um lote para fixar."
      />

      <div role="tablist" aria-label="Filtrar por resultado" className="flex flex-wrap gap-2">
        {ABAS.map((a) => {
          const ativa = a.id === status
          return (
            <button
              key={a.id}
              type="button"
              role="tab"
              aria-selected={ativa}
              onClick={() => {
                setStatus(a.id)
                setPagina(0)
              }}
              className={`inline-flex min-h-11 items-center gap-2 rounded-xl border px-3.5 text-sm font-semibold transition ${
                ativa ? 'border-brand-700 bg-brand-700 text-white' : 'border-ink-200 bg-surface text-ink-700 hover:bg-ink-50'
              }`}
            >
              {a.rotulo}
              <span className={`rounded-md px-1.5 text-xs ${ativa ? 'bg-white/20' : 'bg-ink-100 text-ink-600'}`}>
                {dados ? dados.contagens[a.chave] : '·'}
              </span>
            </button>
          )
        })}
      </div>

      <Card padded>
        <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4 lg:items-end">
          <label className="block">
            <span className="qb-label">Certame</span>
            <select
              className="qb-select"
              value={concurso}
              onChange={(e) => {
                setConcurso(e.target.value)
                setMateria('')
                setPagina(0)
              }}
            >
              <option value="TODOS">Todos</option>
              {certames.map((c) => (
                <option key={c.id} value={c.id}>{c.id}</option>
              ))}
            </select>
          </label>
          <label className="block">
            <span className="qb-label">Matéria</span>
            <select
              className="qb-select"
              value={materia}
              onChange={(e) => {
                setMateria(e.target.value)
                setPagina(0)
              }}
            >
              <option value="">Todas</option>
              {(dados?.materias ?? []).map((m) => (
                <option key={m} value={m}>{m}</option>
              ))}
            </select>
          </label>
          <label className="block">
            <span className="qb-label">Questões para refazer</span>
            <select className="qb-select" value={quantidade} onChange={(e) => setQuantidade(Number(e.target.value))}>
              {[5, 10, 20, 30, 50].map((n) => (
                <option key={n} value={n}>{n}</option>
              ))}
            </select>
          </label>
          <button
            type="button"
            className="qb-btn"
            disabled={montando || !dados || dados.total === 0}
            onClick={() => void refazer()}
          >
            {montando ? <LoaderCircle className="h-4 w-4 animate-spin" aria-hidden="true" /> : <RotateCcw className="h-4 w-4" aria-hidden="true" />}
            Refazer agora
          </button>
        </div>
        <p className="qb-hint">As questões vêm embaralhadas e sem gabarito. Ao acertar, a questão sai de “Errei”.</p>
      </Card>

      {erro ? <ErrorBanner onRetry={carregar}>{erro}</ErrorBanner> : null}
      {!dados && !erro ? <LoadingState label="Carregando suas questões…" /> : null}

      {dados && dados.total === 0 ? (
        <EmptyState
          icon={History}
          title={status === 'DUVIDA' ? 'Nenhuma questão marcada como dúvida' : 'Nada por aqui ainda'}
          description={
            status === 'DUVIDA'
              ? 'Ao resolver uma questão, use o botão “Tive dúvida” para guardá-la aqui.'
              : 'As questões que você responder em Questões, Fixação ou Simulado aparecem aqui.'
          }
        />
      ) : null}

      {dados && dados.itens.length > 0 ? (
        <>
          <p className="text-sm text-ink-600">{dados.total} {dados.total === 1 ? 'questão' : 'questões'}</p>
          <ul className="space-y-2">
            {dados.itens.map((item) => (
              <ItemQuestao key={item.questaoId} item={item} onMudou={carregar} />
            ))}
          </ul>
          {totalPaginas > 1 ? (
            <nav className="flex items-center justify-between" aria-label="Páginas">
              <button type="button" className="qb-btn-ghost" disabled={pagina === 0} onClick={() => setPagina((p) => p - 1)}>
                Anterior
              </button>
              <span className="text-sm text-ink-600">Página {pagina + 1} de {totalPaginas}</span>
              <button
                type="button"
                className="qb-btn-ghost"
                disabled={pagina + 1 >= totalPaginas}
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

function ItemQuestao({ item, onMudou }: { item: ItemRevisao; onMudou: () => void }) {
  const [aberto, setAberto] = useState(false)
  const [detalhe, setDetalhe] = useState<DetalheRevisao | null>(null)
  const [erro, setErro] = useState<string | null>(null)
  const [duvida, setDuvida] = useState(item.duvida)

  useEffect(() => setDuvida(item.duvida), [item.duvida])

  async function abrir() {
    const novo = !aberto
    setAberto(novo)
    if (novo && !detalhe && item.tentativas > 0) {
      try {
        setDetalhe(await api.revisaoQuestao(item.questaoId))
      } catch (e) {
        setErro(e instanceof Error ? e.message : 'Não foi possível abrir a questão.')
      }
    }
  }

  async function alternarDuvida() {
    const novo = !duvida
    setDuvida(novo)
    try {
      await api.marcarDuvida(item.questaoId, novo)
      onMudou()
    } catch {
      setDuvida(!novo)
    }
  }

  const Icone = item.ultimaAcertou === null ? CircleHelp : item.ultimaAcertou ? CheckCircle2 : XCircle
  const cor = item.ultimaAcertou === null ? 'text-accent-700' : item.ultimaAcertou ? 'text-ok-600' : 'text-err-600'
  const resultado =
    item.ultimaAcertou === null ? 'Ainda não respondida' : item.ultimaAcertou ? 'Acertou na última vez' : 'Errou na última vez'

  return (
    <li className="qb-card">
      <div className="flex items-start gap-3 p-4">
        <Icone className={`mt-0.5 h-5 w-5 shrink-0 ${cor}`} aria-hidden="true" />
        <div className="min-w-0 flex-1">
          <p className="text-xs font-semibold text-ink-500">
            {item.materia} · {item.assunto}
            {item.banca ? ` · ${item.banca}` : ''}
            {item.ano ? ` ${item.ano}` : ''}
          </p>
          <p className="mt-1 text-sm text-ink-900">{item.enunciado}</p>
          <p className="mt-1.5 text-xs text-ink-500">
            <span className="sr-only">Resultado: </span>
            {resultado}
            {item.tentativas > 0 ? ` · ${item.acertos} de ${item.tentativas} tentativas certas · ${quando(item.ultimaEm)}` : ''}
            {!item.ativa ? ' · fora de circulação (não entra no refazer)' : ''}
            {item.ativa && !item.noEscopo ? ' · fora do seu plano atual' : ''}
          </p>
        </div>
      </div>
      <div className="flex flex-wrap items-center gap-2 border-t border-ink-100 px-4 py-2">
        {item.tentativas > 0 ? (
          <button type="button" className="qb-link inline-flex min-h-11 items-center gap-1 text-sm" aria-expanded={aberto} onClick={() => void abrir()}>
            <ChevronDown className={`h-4 w-4 transition ${aberto ? 'rotate-180' : ''}`} aria-hidden="true" />
            {aberto ? 'Fechar' : 'Ver resposta e comentário'}
          </button>
        ) : null}
        <button
          type="button"
          onClick={() => void alternarDuvida()}
          aria-pressed={duvida}
          className={`ml-auto inline-flex min-h-9 items-center gap-1.5 rounded-lg border px-2.5 text-xs font-semibold ${
            duvida ? 'border-accent-400 bg-accent-100 text-accent-900' : 'border-ink-200 text-ink-600 hover:bg-ink-50'
          }`}
        >
          <CircleHelp className="h-3.5 w-3.5" aria-hidden="true" />
          {duvida ? 'Marcada como dúvida' : 'Marcar dúvida'}
        </button>
      </div>
      {aberto ? (
        <div className="border-t border-ink-100 p-4">
          {erro ? <ErrorBanner>{erro}</ErrorBanner> : null}
          {!detalhe && !erro ? <LoadingState label="Abrindo a questão…" lines={2} /> : null}
          {detalhe ? <Detalhe detalhe={detalhe} /> : null}
        </div>
      ) : null}
    </li>
  )
}

function Detalhe({ detalhe }: { detalhe: DetalheRevisao }) {
  const ultima = detalhe.tentativas[0]
  return (
    <div className="space-y-3">
      <p className="whitespace-pre-line text-sm leading-relaxed text-ink-900">{detalhe.questao.enunciado}</p>
      <AvisoDestaque enunciado={detalhe.questao.enunciado} />
      <ol className="space-y-1.5">
        {detalhe.questao.alternativas.map((alt, i) => {
          const certa = i === detalhe.correta
          const sua = ultima && i === ultima.escolhida
          return (
            <li
              key={i}
              className={`flex gap-2 rounded-lg border p-2.5 text-sm ${
                certa ? 'border-ok-500 bg-ok-50' : sua ? 'border-err-500 bg-err-50' : 'border-ink-200'
              }`}
            >
              <span className="font-bold text-ink-700">{LETRAS[i]}</span>
              <span className="min-w-0 flex-1 text-ink-900">{alt}</span>
              {certa ? <span className="shrink-0 text-xs font-semibold text-ok-700">Gabarito</span> : null}
              {sua && !certa ? <span className="shrink-0 text-xs font-semibold text-err-700">Sua última resposta</span> : null}
              {sua && certa ? <span className="sr-only">Sua última resposta</span> : null}
            </li>
          )
        })}
      </ol>
      {detalhe.explicacao ? (
        <div className="rounded-lg bg-ink-50 p-3 text-sm leading-relaxed text-ink-800">
          <p className="mb-1 text-xs font-semibold text-ink-500">Comentário</p>
          <p className="whitespace-pre-line">{detalhe.explicacao}</p>
          {detalhe.fundamento ? <p className="mt-2 text-xs text-ink-600">Fundamento: {detalhe.fundamento}</p> : null}
        </div>
      ) : null}
      <p className="text-xs text-ink-500">
        Suas respostas:{' '}
        {detalhe.tentativas.map((t) => `${t.letra} (${t.acertou ? 'certa' : 'errada'}, ${quando(t.em)})`).join(' · ')}
      </p>
    </div>
  )
}
