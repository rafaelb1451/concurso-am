import { useCallback, useEffect, useId, useMemo, useRef, useState } from 'react'
import { ArrowLeft, Clock, FileText, PenLine, Sparkles, Trash2 } from 'lucide-react'
import {
  api,
  type DiscursivaAcesso,
  type DiscursivaCertame,
  type DiscursivaResposta,
  type DiscursivaRespostaResumo,
  type DiscursivaTema,
  type DiscursivaTemaResumo,
} from './api'
import { contarTexto, faixaLinhas, formatarTempo, ROTULO_FORMACAO, rotuloTipoTema } from './discursiva'
import { Card, EmptyState, ErrorBanner, InfoBanner, LoadingState, PageHeader, SuccessBanner } from './ui'

type Tela =
  | { nome: 'lista' }
  | { nome: 'escrever'; temaId: number }
  | { nome: 'resultado'; respostaId: number }
  | { nome: 'evolucao' }

function mensagem(e: unknown, padrao: string): string {
  return e instanceof Error && e.message ? e.message : padrao
}

function dataCurta(iso: string | null): string {
  return iso ? new Date(iso).toLocaleDateString('pt-BR') : ''
}

export default function Discursiva({ onConhecerPlus }: { onConhecerPlus?: () => void }) {
  const [tela, setTela] = useState<Tela>({ nome: 'lista' })
  const [acesso, setAcesso] = useState<DiscursivaAcesso | null>(null)
  const [certames, setCertames] = useState<DiscursivaCertame[] | null>(null)
  const [certame, setCertame] = useState('')
  const [temas, setTemas] = useState<DiscursivaTemaResumo[] | null>(null)
  const [erro, setErro] = useState<string | null>(null)

  const carregarBase = useCallback(async () => {
    setErro(null)
    try {
      const [a, c] = await Promise.all([api.discursivaAcesso(), api.discursivaCertames()])
      setAcesso(a)
      // certames do plano primeiro, para o aluno pago não ter de procurar o seu
      c.sort((x, y) => Number(y.liberado) - Number(x.liberado) || x.certame.localeCompare(y.certame))
      setCertames(c)
      setCertame((atual) => atual || (c.find((x) => x.liberado) ?? c[0])?.certame || '')
    } catch (e) {
      setErro(mensagem(e, 'Não foi possível carregar o treino de discursiva.'))
    }
  }, [])

  useEffect(() => {
    void carregarBase()
  }, [carregarBase])

  const carregarTemas = useCallback(async (codigo: string) => {
    if (!codigo) return
    setTemas(null)
    try {
      setTemas(await api.discursivaTemas(codigo))
    } catch (e) {
      setTemas([])
      setErro(mensagem(e, 'Não foi possível carregar os temas.'))
    }
  }, [])

  useEffect(() => {
    if (tela.nome === 'lista') void carregarTemas(certame)
  }, [certame, tela.nome, carregarTemas])

  const voltar = () => {
    void carregarBase()
    setTela({ nome: 'lista' })
  }

  if (tela.nome === 'escrever') {
    return (
      <Escrever
        temaId={tela.temaId}
        onVoltar={voltar}
        onEnviada={(r) => setTela({ nome: 'resultado', respostaId: r.resumo.id })}
      />
    )
  }
  if (tela.nome === 'resultado') {
    return <Resultado respostaId={tela.respostaId} acesso={acesso} onVoltar={voltar} onConhecerPlus={onConhecerPlus} />
  }
  if (tela.nome === 'evolucao') {
    return <Evolucao onVoltar={voltar} onAbrir={(id) => setTela({ nome: 'resultado', respostaId: id })} />
  }

  const atual = certames?.find((c) => c.certame === certame)
  return (
    <div className="space-y-5">
      <PageHeader
        eyebrow="Prova discursiva"
        title="Treino de discursiva"
        description="Escreva redações, questões discursivas e situações-problema no limite de linhas da prova, compare com o espelho e avalie o próprio texto por critério."
        actions={
          <button type="button" className="qb-btn-ghost" onClick={() => setTela({ nome: 'evolucao' })}>
            Minha evolução
          </button>
        }
      />
      {erro ? <ErrorBanner onRetry={() => void carregarBase()}>{erro}</ErrorBanner> : null}
      {acesso ? <CotaSemanal acesso={acesso} onConhecerPlus={onConhecerPlus} /> : null}

      {!certames ? (
        <LoadingState label="Carregando certames…" />
      ) : certames.length === 0 ? (
        <EmptyState icon={FileText} title="Ainda não há temas de discursiva" description="Os temas aparecem aqui conforme são publicados." />
      ) : (
        <>
          <div className="flex flex-wrap gap-2" role="group" aria-label="Certame">
            {certames.map((c) => (
              <button
                key={c.certame}
                type="button"
                className={`qb-chip min-h-9 px-3 py-1.5 ${c.certame === certame ? 'bg-brand-700 text-white' : 'bg-ink-100 text-ink-700'}`}
                aria-pressed={c.certame === certame}
                onClick={() => setCertame(c.certame)}
              >
                {c.certame} · {c.temas}
                {c.liberado ? '' : ' (fora do plano)'}
              </button>
            ))}
          </div>
          {atual && !atual.liberado ? (
            <InfoBanner>
              O certame {atual.certame} não está no seu plano. Troque de certame ou conheça o Plus para treinar nele.
            </InfoBanner>
          ) : null}
          {!temas ? (
            <LoadingState label="Carregando temas…" />
          ) : (
            <ul className="grid gap-3 sm:grid-cols-2" aria-label="Temas">
              {temas.map((t) => (
                <li key={t.id}>
                  <Card padded className="flex h-full flex-col gap-2">
                    <div className="flex flex-wrap items-center gap-2 text-xs text-ink-500">
                      <span className="qb-chip bg-brand-50 text-brand-800">{rotuloTipoTema(t.tipo)}</span>
                      {t.formacao ? <span>{ROTULO_FORMACAO[t.formacao] ?? t.formacao}</span> : null}
                      <span>
                        {faixaLinhas(t.limiteLinhas, t.linhasMinimas)} · {t.pontuacaoMaxima} pontos
                      </span>
                    </div>
                    <h2 className="text-base font-semibold text-ink-900">{t.titulo}</h2>
                    <p className="text-sm text-ink-500">{t.assunto}</p>
                    <p className="mt-auto text-xs text-ink-500">
                      {t.tentativas > 0
                        ? `${t.tentativas} ${t.tentativas === 1 ? 'envio' : 'envios'}${t.melhorNota !== null ? ` · melhor nota ${t.melhorNota}/${t.pontuacaoMaxima}` : ''}`
                        : 'Nenhum envio ainda'}
                      {t.temRascunho ? ' · rascunho salvo' : ''}
                    </p>
                    <button type="button" className="qb-btn" onClick={() => setTela({ nome: 'escrever', temaId: t.id })}>
                      <PenLine className="h-4 w-4" aria-hidden="true" />
                      {t.temRascunho ? 'Continuar rascunho' : 'Escrever'}
                      <span className="sr-only"> — {t.titulo}</span>
                    </button>
                  </Card>
                </li>
              ))}
            </ul>
          )}
        </>
      )}
    </div>
  )
}

function CotaSemanal({ acesso, onConhecerPlus }: { acesso: DiscursivaAcesso; onConhecerPlus?: () => void }) {
  if (acesso.limiteSemanal === null) return null
  return (
    <InfoBanner>
      Plano Gratuito: {acesso.restantesSemana ?? 0} de {acesso.limiteSemanal} envios restantes nesta semana. Rascunhos não contam.{' '}
      {onConhecerPlus ? (
        <button type="button" className="font-semibold underline" onClick={onConhecerPlus}>
          Ver planos
        </button>
      ) : null}
    </InfoBanner>
  )
}

function Escrever({
  temaId,
  onVoltar,
  onEnviada,
}: {
  temaId: number
  onVoltar: () => void
  onEnviada: (r: DiscursivaResposta) => void
}) {
  const [dados, setDados] = useState<DiscursivaTema | null>(null)
  const [texto, setTexto] = useState('')
  const [segundos, setSegundos] = useState(0)
  const [rodando, setRodando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [ocupado, setOcupado] = useState(false)
  const campo = useId()

  useEffect(() => {
    let vivo = true
    api
      .discursivaTema(temaId)
      .then((d) => {
        if (!vivo) return
        setDados(d)
        setTexto(d.rascunho?.texto ?? '')
        setSegundos(d.rascunho?.resumo.tempoSegundos ?? 0)
      })
      .catch((e) => vivo && setErro(mensagem(e, 'Não foi possível abrir o tema.')))
    return () => {
      vivo = false
    }
  }, [temaId])

  useEffect(() => {
    if (!rodando) return
    const id = window.setInterval(() => setSegundos((s) => s + 1), 1000)
    return () => window.clearInterval(id)
  }, [rodando])

  const contagem = useMemo(() => contarTexto(texto), [texto])
  const limite = dados?.tema.limiteLinhas ?? 0
  const acima = limite > 0 && contagem.linhas > limite
  const minimo = dados?.tema.linhasMinimas ?? 0
  const abaixo = contagem.linhas > 0 && contagem.linhas < minimo

  async function salvar() {
    setOcupado(true)
    setErro(null)
    setAviso(null)
    try {
      await api.discursivaSalvarRascunho(temaId, texto, segundos)
      setAviso('Rascunho salvo.')
    } catch (e) {
      setErro(mensagem(e, 'Não foi possível salvar o rascunho.'))
    } finally {
      setOcupado(false)
    }
  }

  async function enviar() {
    if (acima && !window.confirm(`Seu texto passa do limite de ${limite} linhas. Na prova, o que passa não é corrigido. Enviar mesmo assim?`)) return
    if (abaixo && !window.confirm(`Seu texto está abaixo do mínimo de ${minimo} linhas, o que na prova pode custar pontos ou zerar. Enviar mesmo assim?`)) return
    setOcupado(true)
    setErro(null)
    setAviso(null)
    setRodando(false)
    try {
      onEnviada(await api.discursivaEnviar(temaId, texto, segundos))
    } catch (e) {
      setErro(mensagem(e, 'Não foi possível enviar a resposta.'))
      setOcupado(false)
    }
  }

  if (!dados) {
    return erro ? (
      <div className="space-y-4">
        <ErrorBanner>{erro}</ErrorBanner>
        <button type="button" className="qb-btn-ghost" onClick={onVoltar}>Voltar</button>
      </div>
    ) : (
      <LoadingState label="Abrindo o tema…" />
    )
  }
  const t = dados.tema
  return (
    <div className="space-y-4">
      <button type="button" className="qb-btn-ghost" onClick={onVoltar}>
        <ArrowLeft className="h-4 w-4" aria-hidden="true" /> Temas
      </button>
      <PageHeader
        eyebrow={`${t.certame} · ${rotuloTipoTema(t.tipo)}${t.formacao ? ` · ${ROTULO_FORMACAO[t.formacao] ?? t.formacao}` : ''}`}
        title={t.titulo}
        description={`${faixaLinhas(t.limiteLinhas, t.linhasMinimas)} · ${t.pontuacaoMaxima} pontos`}
      />
      <Card padded>
        <p className="whitespace-pre-line text-sm leading-relaxed text-ink-800">{dados.enunciado}</p>
      </Card>
      {erro ? <ErrorBanner>{erro}</ErrorBanner> : null}
      {aviso ? <SuccessBanner>{aviso}</SuccessBanner> : null}
      <Card padded className="space-y-3">
        <label htmlFor={campo} className="qb-label">Seu texto</label>
        <textarea
          id={campo}
          className="qb-textarea min-h-[18rem] w-full"
          value={texto}
          onChange={(e) => setTexto(e.target.value)}
          aria-describedby={`${campo}-info`}
          spellCheck
          lang="pt-BR"
        />
        <div id={`${campo}-info`} className="flex flex-wrap items-center justify-between gap-2 text-sm">
          <p aria-live="polite" className={acima ? 'font-semibold text-err-700' : 'text-ink-600'}>
            {contagem.linhas} de {limite} linhas (estimativa) · {contagem.palavras} palavras · {contagem.caracteres} caracteres
            {acima ? ' — acima do limite' : ''}
            {abaixo ? ` — abaixo do mínimo de ${minimo}` : ''}
          </p>
          <div className="flex items-center gap-2">
            <span className="flex items-center gap-1 tabular-nums text-ink-600" aria-label="Tempo de escrita">
              <Clock className="h-4 w-4" aria-hidden="true" /> {formatarTempo(segundos)}
            </span>
            <button type="button" className="qb-btn-ghost" onClick={() => setRodando((r) => !r)} aria-pressed={rodando}>
              {rodando ? 'Pausar cronômetro' : 'Cronometrar'}
            </button>
          </div>
        </div>
        <p className="text-xs text-ink-500">
          A linha é estimada em cerca de 90 caracteres, como numa folha de texto definitivo. A contagem do servidor é a que vale.
        </p>
        <div className="flex flex-wrap gap-2">
          <button type="button" className="qb-btn-ghost" disabled={ocupado || !texto.trim()} onClick={() => void salvar()}>
            Salvar rascunho
          </button>
          <button type="button" className="qb-btn" disabled={ocupado || texto.trim().length < 20} onClick={() => void enviar()}>
            Enviar e ver o espelho
          </button>
        </div>
      </Card>
    </div>
  )
}

function Resultado({
  respostaId,
  acesso,
  onVoltar,
  onConhecerPlus,
}: {
  respostaId: number
  acesso: DiscursivaAcesso | null
  onVoltar: () => void
  onConhecerPlus?: () => void
}) {
  const [resp, setResp] = useState<DiscursivaResposta | null>(null)
  const [notas, setNotas] = useState<Record<number, string>>({})
  const [erro, setErro] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [ocupado, setOcupado] = useState(false)
  const inicial = useRef(false)

  const aplicar = useCallback((r: DiscursivaResposta) => {
    setResp(r)
    if (!inicial.current || r.notas.length > 0) {
      setNotas(Object.fromEntries(r.notas.map((n) => [n.criterioId, String(n.nota)])))
      inicial.current = true
    }
  }, [])

  useEffect(() => {
    let vivo = true
    api
      .discursivaResposta(respostaId)
      .then((r) => vivo && aplicar(r))
      .catch((e) => vivo && setErro(mensagem(e, 'Não foi possível abrir a resposta.')))
    return () => {
      vivo = false
    }
  }, [respostaId, aplicar])

  if (!resp) {
    return erro ? (
      <div className="space-y-4">
        <ErrorBanner>{erro}</ErrorBanner>
        <button type="button" className="qb-btn-ghost" onClick={onVoltar}>Voltar</button>
      </div>
    ) : (
      <LoadingState label="Abrindo a resposta…" />
    )
  }
  const espelho = resp.espelho
  const max = resp.resumo.pontuacaoMaxima
  const criterios = espelho?.criterios ?? []
  const completo = criterios.length > 0 && criterios.every((c) => notas[c.id] !== undefined && notas[c.id] !== '')
  const total = criterios.reduce((soma, c) => soma + (Number(notas[c.id]) || 0), 0)
  const invalido = criterios.some((c) => {
    const n = Number(notas[c.id])
    return notas[c.id] !== undefined && notas[c.id] !== '' && (!Number.isInteger(n) || n < 0 || n > c.pontosMax)
  })

  async function salvarNotas() {
    setOcupado(true)
    setErro(null)
    setAviso(null)
    try {
      aplicar(await api.discursivaAutoavaliar(respostaId, criterios.map((c) => ({ criterioId: c.id, nota: Number(notas[c.id]) }))))
      setAviso('Autoavaliação salva.')
    } catch (e) {
      setErro(mensagem(e, 'Não foi possível salvar a autoavaliação.'))
    } finally {
      setOcupado(false)
    }
  }

  async function corrigirIa() {
    setOcupado(true)
    setErro(null)
    setAviso(null)
    try {
      aplicar(await api.discursivaCorrecaoIa(respostaId))
    } catch (e) {
      setErro(mensagem(e, 'A correção assistida está indisponível agora.'))
    } finally {
      setOcupado(false)
    }
  }

  async function excluir() {
    if (!window.confirm('Apagar este texto e a autoavaliação? Não dá para desfazer. Em plano gratuito o envio continua contando no limite da semana.')) return
    try {
      await api.discursivaExcluir(respostaId)
      onVoltar()
    } catch (e) {
      setErro(mensagem(e, 'Não foi possível excluir.'))
    }
  }

  return (
    <div className="space-y-4">
      <button type="button" className="qb-btn-ghost" onClick={onVoltar}>
        <ArrowLeft className="h-4 w-4" aria-hidden="true" /> Temas
      </button>
      <PageHeader
        eyebrow="Espelho de correção"
        title={resp.resumo.temaTitulo}
        description={`${resp.resumo.linhas} de ${resp.limiteLinhas} linhas (estimativa) · ${resp.resumo.palavras} palavras${resp.resumo.tempoSegundos ? ` · ${formatarTempo(resp.resumo.tempoSegundos)}` : ''}`}
      />
      <InfoBanner>
        Espelho autoral do QB, no estilo da banca. Não é o gabarito oficial: use para comparar e se avaliar com honestidade.
      </InfoBanner>
      {erro ? <ErrorBanner>{erro}</ErrorBanner> : null}
      {aviso ? <SuccessBanner>{aviso}</SuccessBanner> : null}

      <Card padded>
        <h2 className="text-sm font-semibold text-ink-900">Seu texto</h2>
        <p className="mt-2 whitespace-pre-line text-sm leading-relaxed text-ink-800">{resp.texto}</p>
      </Card>

      {espelho ? (
        <>
          <Card padded className="space-y-3">
            <h2 className="text-sm font-semibold text-ink-900">Autoavaliação por critério</h2>
            <ul className="space-y-3">
              {criterios.map((c) => (
                <li key={c.id} className="rounded-lg border border-ink-200 p-3">
                  <div className="flex flex-col gap-2 sm:flex-row sm:items-start sm:justify-between">
                    <div className="min-w-0 flex-1">
                      <p className="text-sm font-semibold text-ink-900">{c.nome}</p>
                      <p className="mt-1 text-sm text-ink-600">{c.descricao}</p>
                    </div>
                    <label className="flex items-center gap-2 text-sm text-ink-700">
                      <span>Nota (0 a {c.pontosMax})</span>
                      <input
                        type="number"
                        inputMode="numeric"
                        min={0}
                        max={c.pontosMax}
                        step={1}
                        className="qb-input w-20"
                        aria-label={`Nota em ${c.nome}, de 0 a ${c.pontosMax}`}
                        value={notas[c.id] ?? ''}
                        onChange={(e) => setNotas((n) => ({ ...n, [c.id]: e.target.value }))}
                      />
                    </label>
                  </div>
                </li>
              ))}
            </ul>
            <div className="flex flex-wrap items-center justify-between gap-2">
              <p className="text-base font-semibold text-ink-900" aria-live="polite">
                Total: {total}/{max}
              </p>
              <button type="button" className="qb-btn" disabled={ocupado || !completo || invalido} onClick={() => void salvarNotas()}>
                Salvar autoavaliação
              </button>
            </div>
            {invalido ? <p className="text-sm text-err-700" role="alert">Use notas inteiras dentro do peso de cada critério.</p> : null}
          </Card>

          <Card padded>
            <h2 className="text-sm font-semibold text-ink-900">Resposta-modelo</h2>
            <p className="mt-2 whitespace-pre-line text-sm leading-relaxed text-ink-800">{espelho.respostaModelo}</p>
          </Card>

          {espelho.errosComuns.length > 0 ? (
            <Card padded>
              <h2 className="text-sm font-semibold text-ink-900">Erros comuns</h2>
              <ul className="mt-2 list-disc space-y-1 pl-5 text-sm text-ink-800">
                {espelho.errosComuns.map((e) => (
                  <li key={e}>{e}</li>
                ))}
              </ul>
            </Card>
          ) : null}

          {espelho.fundamento ? (
            <Card padded>
              <h2 className="text-sm font-semibold text-ink-900">Fundamento</h2>
              <p className="mt-2 text-sm text-ink-700">{espelho.fundamento}</p>
            </Card>
          ) : null}
        </>
      ) : null}

      <Card padded className="space-y-3">
        <h2 className="flex items-center gap-2 text-sm font-semibold text-ink-900">
          <Sparkles className="h-4 w-4 text-accent-600" aria-hidden="true" /> Correção assistida por IA
        </h2>
        {resp.correcaoIa ? <p className="whitespace-pre-line text-sm leading-relaxed text-ink-800">{resp.correcaoIa}</p> : null}
        {acesso?.correcaoIa ? (
          <>
            <p className="text-xs text-ink-500">
              Ao pedir a correção, o seu texto é enviado ao provedor do Tutor de IA (que pode processar dados fora do Brasil). Não escreva dados pessoais no texto. Cada pedido gasta uma pergunta da cota diária do Tutor. A nota sugerida é só apoio de estudo.
            </p>
            <button type="button" className="qb-btn-ghost" disabled={ocupado} onClick={() => void corrigirIa()}>
              {resp.correcaoIa ? 'Corrigir de novo com IA' : 'Corrigir com IA'}
            </button>
          </>
        ) : (
          <p className="text-sm text-ink-600">
            A correção assistida por IA faz parte do plano Plus.{' '}
            {onConhecerPlus ? (
              <button type="button" className="font-semibold underline" onClick={onConhecerPlus}>Conheça o Plus</button>
            ) : null}
          </p>
        )}
      </Card>

      <button type="button" className="qb-btn-ghost" onClick={() => void excluir()}>
        <Trash2 className="h-4 w-4" aria-hidden="true" /> Apagar este texto
      </button>
    </div>
  )
}

function Evolucao({ onVoltar, onAbrir }: { onVoltar: () => void; onAbrir: (id: number) => void }) {
  const [lista, setLista] = useState<DiscursivaRespostaResumo[] | null>(null)
  const [erro, setErro] = useState<string | null>(null)

  useEffect(() => {
    api.discursivaHistorico().then(setLista).catch((e) => {
      setLista([])
      setErro(mensagem(e, 'Não foi possível carregar o histórico.'))
    })
  }, [])

  const cronologica = useMemo(() => [...(lista ?? [])].reverse(), [lista])
  return (
    <div className="space-y-4">
      <button type="button" className="qb-btn-ghost" onClick={onVoltar}>
        <ArrowLeft className="h-4 w-4" aria-hidden="true" /> Temas
      </button>
      <PageHeader eyebrow="Discursiva" title="Minha evolução" description="Suas tentativas enviadas, da mais antiga à mais recente, com a nota da autoavaliação." />
      {erro ? <ErrorBanner>{erro}</ErrorBanner> : null}
      {!lista ? (
        <LoadingState />
      ) : cronologica.length === 0 ? (
        <EmptyState icon={PenLine} title="Nenhum envio ainda" description="Envie um texto para começar a acompanhar a evolução." />
      ) : (
        <ol className="space-y-2" aria-label="Tentativas">
          {cronologica.map((r) => {
            const pct = r.notaTotal === null ? 0 : Math.round((r.notaTotal / r.pontuacaoMaxima) * 100)
            return (
              <li key={r.id}>
                <Card padded className="space-y-2">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <p className="text-sm font-semibold text-ink-900">{r.temaTitulo}</p>
                    <p className="text-xs text-ink-500">{dataCurta(r.enviadaEm)} · {r.linhas} linhas</p>
                  </div>
                  <div className="flex items-center gap-3">
                    <div className="h-2 flex-1 overflow-hidden rounded-full bg-ink-100" role="img" aria-label={r.notaTotal === null ? 'Sem autoavaliação' : `${pct}% da pontuação`}>
                      <div className="h-full bg-brand-600" style={{ width: `${pct}%` }} />
                    </div>
                    <span className="w-20 text-right text-sm tabular-nums text-ink-700">
                      {r.notaTotal === null ? 'sem nota' : `${r.notaTotal}/${r.pontuacaoMaxima}`}
                    </span>
                    <button type="button" className="qb-btn-ghost" onClick={() => onAbrir(r.id)}>
                      Abrir<span className="sr-only"> {r.temaTitulo}</span>
                    </button>
                  </div>
                </Card>
              </li>
            )
          })}
        </ol>
      )}
    </div>
  )
}
