import { lazy, Suspense, useCallback, useEffect, useMemo, useState } from 'react'
import CentralAjuda from './CentralAjuda'
import AvisoCookies from './AvisoCookies'
import Novidades from './Novidades'
import { visitouAntes } from './novidades'
import {
  api,
  ApiError,
  type Answer,
  type AssinaturaAtual,
  type Auth as AuthData,
  type Banca,
  type Concurso,
  type Desempenho,
  type Question,
  type Topico,
  type Usuario,
  TOKEN_LEGADO,
} from './api'
import { ABAS, AppHeader, MaisSheet, MobileTabBar, type Aba } from './AppShell'
import JurisprudenciaCards, { useCardsJurisprudencia } from './JurisprudenciaCards'
import type { EstudoJurisprudencia } from './Jurisprudencia'
import { EstudoQuestao, FimSessao, TreinoInicio } from './Treino'
import AuthScreen from './Auth'
import ContaSeguranca from './ContaSeguranca'
import SiteHeader, { SiteFooter, type PaginaPublica } from './SiteHeader'
import Landing from './Inicio'
import PraticaGratis from './PraticaGratis'
import { certamesDaAssinatura, tutorIaDaAssinatura } from './plano'
import { ErrorBanner, InfoBanner, LoadingState } from './ui'

// Abas pesadas só carregam quando o aluno abre a seção (code splitting).
const Fixacao = lazy(() => import('./Fixacao'))
const Simulado = lazy(() => import('./Simulado'))
const Evolucao = lazy(() => import('./Evolucao'))
const Certames = lazy(() => import('./Certames'))
const Planos = lazy(() => import('./Planos'))
const Admin = lazy(() => import('./Admin'))
const Hoje = lazy(() => import('./planejamento/Hoje'))
const Editais = lazy(() => import('./planejamento/Editais'))
const RevisaoQuestoes = lazy(() => import('./RevisaoQuestoes'))
const Jurisprudencia = lazy(() => import('./Jurisprudencia'))
const Discursiva = lazy(() => import('./Discursiva'))

/** Fora de questão em andamento, prova, escrita e pagamento, onde o card só atrapalharia. */
const ABAS_COM_CARDS: Aba[] = ['hoje', 'revisao', 'evolucao', 'certames', 'editais']

type Fase = 'inicio' | 'estudando' | 'fim'

const LETRAS = ['A', 'B', 'C', 'D', 'E']

/** Endereço atual sem `?assinatura=` e `?aba=`; os parâmetros UTM ficam (o funil lê a origem deles). */
function enderecoLimpo(): string {
  const url = new URL(window.location.href)
  url.searchParams.delete('assinatura')
  url.searchParams.delete('aba')
  return url.pathname + url.search + url.hash
}

export default function App() {
  const [usuario, setUsuario] = useState<Usuario | null>(null)
  const [checandoSessao, setChecandoSessao] = useState(true)
  const [assinatura, setAssinatura] = useState<AssinaturaAtual | null>(null)
  /**
   * Retorno do checkout do PagBank (`/?assinatura=sucesso|cancelado`). Quem libera o plano é o
   * webhook, que pode chegar alguns segundos depois do redirecionamento: por isso o app
   * consulta a assinatura de novo até ela liberar (ou desistir com uma mensagem clara).
   */
  const [retornoPagamento, setRetornoPagamento] = useState<
    'aguardando' | 'liberado' | 'demorando' | 'cancelado' | null
  >(() => {
    const valor = new URLSearchParams(window.location.search).get('assinatura')
    if (valor === 'sucesso') return 'aguardando'
    if (valor === 'cancelado') return 'cancelado'
    return null
  })
  /**
   * Link direto: `/?aba=pratica` abre a prática grátis para o visitante (anúncios) e `/?aba=planos`
   * abre os planos para quem está logado (e-mail de checkout abandonado).
   */
  const [abaDaUrl] = useState(() => new URLSearchParams(window.location.search).get('aba'))
  const paginaInicial: PaginaPublica = abaDaUrl === 'pratica' ? 'pratica' : 'inicio'
  const [paginaPublica, setPaginaPublica] = useState<PaginaPublica>(paginaInicial)
  const [mostrarAuth, setMostrarAuth] = useState(false)
  // lido na abertura, antes de a pessoa responder o aviso de cookies desta visita
  const [voltandoAoSite] = useState(visitouAntes)
  /** Se o login foi aberto pelo botão "Assinar", volta direto para Planos. */
  const [intentAuth, setIntentAuth] = useState<'planos' | null>(null)
  const [modoAuth, setModoAuth] = useState<'login' | 'cadastro'>('login')
  const [topico, setTopico] = useState<Topico[]>([])
  const [desempenho, setDesempenho] = useState<Desempenho | null>(null)
  const [bancas, setBancas] = useState<Banca[]>([])
  const [concursos, setConcursos] = useState<Concurso[]>([])
  const [banca, setBanca] = useState('TODAS')
  const [concurso, setConcurso] = useState('TODOS')
  const [aba, setAba] = useState<Aba>('treino')
  const [maisAberto, setMaisAberto] = useState(false)
  const [carregando, setCarregando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)
  /** Limite diário do FREE: quantas restam (null = ilimitado) e a mensagem do 429 ao estourar. */
  const [restantesHoje, setRestantesHoje] = useState<number | null>(null)
  const [limiteAtingido, setLimiteAtingido] = useState<string | null>(null)
  const [carregandoFiltros, setCarregandoFiltros] = useState(true)
  const [bancasIndisponiveis, setBancasIndisponiveis] = useState(false)
  const [concursosIndisponiveis, setConcursosIndisponiveis] = useState(false)

  const [fase, setFase] = useState<Fase>('inicio')
  const [materia, setMateria] = useState('')
  const [assunto, setAssunto] = useState('')
  const [quantidade, setQuantidade] = useState(10)
  const [modoTempo, setModoTempo] = useState<'pomodoro' | 'livre'>('pomodoro')
  const [duracaoSessao, setDuracaoSessao] = useState(25)

  const [sessao, setSessao] = useState<Question[]>([])
  const [indice, setIndice] = useState(0)
  const [resposta, setResposta] = useState<Answer | null>(null)
  const [escolhida, setEscolhida] = useState<number | null>(null)
  const [acertos, setAcertos] = useState(0)

  useEffect(() => {
    // A sessão está no cookie HttpOnly; perguntar ao servidor é a única forma de saber.
    // Se ainda houver o token antigo no localStorage, esta chamada o envia e o servidor
    // devolve o cookie — a cópia local pode então ser apagada.
    api.usuario()
      .then((dados) => {
        setUsuario(dados)
        localStorage.removeItem(TOKEN_LEGADO)
      })
      .catch(() => {
        localStorage.removeItem(TOKEN_LEGADO)
        setUsuario(null)
      })
      .finally(() => setChecandoSessao(false))
  }, [])

  // Plano e escopo por certame alimentam badge, filtros e bloqueios. Se o endpoint
  // ainda não existir (backend antigo), a UI segue sem escopo (FREE).
  useEffect(() => {
    if (!usuario) {
      setAssinatura(null)
      return
    }
    let ativo = true
    api.assinatura()
      .then((atual) => {
        if (ativo) setAssinatura(atual)
      })
      .catch(() => {
        if (ativo) setAssinatura(null)
      })
    return () => {
      ativo = false
    }
  }, [usuario])

  // Tira ?assinatura= e ?aba= da barra de endereço (recarregar a página não repete o efeito).
  // ?aba=pratica fica até o visitante sair da tela: recarregar, ou abrir no navegador a partir
  // do Instagram, precisa cair de novo na prática.
  useEffect(() => {
    const params = new URLSearchParams(window.location.search)
    if (params.has('assinatura') || (params.has('aba') && params.get('aba') !== 'pratica')) {
      window.history.replaceState(window.history.state, '', enderecoLimpo())
    }
  }, [])

  useEffect(() => {
    if (usuario?.id && abaDaUrl === 'planos') setAba('planos')
  }, [usuario?.id, abaDaUrl])

  // Depois do checkout: consulta a assinatura até o webhook liberar o plano (~2 min no máximo).
  useEffect(() => {
    if (!usuario || retornoPagamento !== 'aguardando') return
    let ativo = true
    let tentativas = 0
    async function consultar() {
      tentativas += 1
      try {
        const atual = await api.assinatura()
        if (!ativo) return
        setAssinatura(atual)
        if (atual.liberaPro) {
          setRetornoPagamento('liberado')
          return
        }
      } catch {
        // falha de rede pontual: tenta de novo no próximo ciclo
      }
      if (!ativo) return
      if (tentativas >= 30) {
        setRetornoPagamento('demorando')
        return
      }
      timer = window.setTimeout(consultar, 4000)
    }
    let timer = window.setTimeout(consultar, 1500)
    return () => {
      ativo = false
      window.clearTimeout(timer)
    }
  }, [usuario, retornoPagamento])

  // Abas e páginas públicas viram entradas no histórico: o "voltar" do navegador
  // percorre o que o usuário abriu e, na primeira entrada, volta à página inicial
  // (em vez de sair do site).
  useEffect(() => {
    function aoVoltarHistorico(evento: PopStateEvent) {
      const estado = evento.state as { t?: string; a?: Aba; p?: PaginaPublica } | null
      if (estado?.t === 'aba' && estado.a) {
        setAba(estado.a)
        setEstudoInicial(null)
        setMostrarAuth(false)
        setIntentAuth(null)
        return
      }
      if (estado?.t === 'pub' && estado.p) {
        setPaginaPublica(estado.p)
        setMostrarAuth(false)
        setIntentAuth(null)
        return
      }
      if (estado?.t === 'auth') {
        if (!usuario) setMostrarAuth(true)
        return
      }
      // entrada inicial (sem estado): volta ao início, sem sair do site
      setMostrarAuth(false)
      setIntentAuth(null)
      if (usuario) setAba(abaInicial)
      else setPaginaPublica(paginaInicial)
    }
    window.addEventListener('popstate', aoVoltarHistorico)
    return () => window.removeEventListener('popstate', aoVoltarHistorico)
  }, [usuario, paginaInicial])

  /**
   * Quem já tem plano de estudos abre o app no painel "Hoje" (o cronograma é a tela central);
   * quem ainda não tem continua caindo em Questões, com o atalho "Hoje" na navegação.
   */
  const [abaInicial, setAbaInicial] = useState<Aba>('treino')
  /** null = ainda não sabemos; false mostra o convite para montar o cronograma. */
  const [temPlano, setTemPlano] = useState<boolean | null>(null)
  useEffect(() => {
    if (!usuario) return
    let ativo = true
    api
      .planoEstudo()
      .then((r) => {
        if (!ativo) return
        setTemPlano(Boolean(r.plano))
        if (!r.plano) return
        setAbaInicial('hoje')
        setAba((atual) => (atual === 'treino' && fase === 'inicio' ? 'hoje' : atual))
      })
      .catch(() => undefined)
    return () => {
      ativo = false
    }
    // só na entrada do usuário: trocar de aba depois não deve ser desfeito
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [usuario?.id])

  // Cards de jurisprudência nas outras abas: tocar num deles abre o enunciado na aba Jurisprudência.
  const cardsJurisprudencia = useCardsJurisprudencia(usuario?.id)
  const [cardsFechados, setCardsFechados] = useState(false)
  const [giroCards, setGiroCards] = useState(0)
  const [estudoInicial, setEstudoInicial] = useState<EstudoJurisprudencia | null>(null)

  function faixaJurisprudencia(className: string) {
    if (cardsFechados) return null
    return (
      <JurisprudenciaCards
        cards={cardsJurisprudencia}
        giro={giroCards}
        className={className}
        onFechar={() => setCardsFechados(true)}
        onAbrir={(item, baralho) => {
          trocarAba('jurisprudencia')
          setEstudoInicial({ item, baralho })
        }}
      />
    )
  }

  function trocarAba(nova: Aba) {
    setAba(nova)
    setEstudoInicial(null)
    setGiroCards((n) => n + 1)
    window.history.pushState({ t: 'aba', a: nova }, '')
  }

  function trocarPaginaPublica(pagina: PaginaPublica) {
    setPaginaPublica(pagina)
    window.history.pushState({ t: 'pub', p: pagina }, '', enderecoLimpo())
  }

  function onAutenticado(auth: AuthData) {
    // ponto único: vale para login por e-mail e por Google (o token já veio no cookie HttpOnly)
    setUsuario(auth.usuario)
    setMostrarAuth(false)
    setMaisAberto(false)
    // a entrada de login vira a entrada inicial do app (sem deixar histórico "morto")
    const destino: Aba = intentAuth === 'planos' ? 'planos' : 'treino'
    setAba(destino)
    window.history.replaceState({ t: 'aba', a: destino }, '')
    setIntentAuth(null)
  }

  async function sair() {
    try {
      await api.logout()
    } finally {
      localStorage.removeItem(TOKEN_LEGADO)
      setUsuario(null)
      setAssinatura(null)
      setDesempenho(null)
      setFase('inicio')
      setAba('treino')
      setMaisAberto(false)
      setPaginaPublica('inicio')
    }
  }

  const carregarPainel = useCallback(async () => {
    try {
      const [t, d] = await Promise.all([
        api.topicos(banca, concurso),
        api.desempenho(banca, concurso),
      ])
      setTopico(t)
      setDesempenho(d)
      setErro(null)
    } catch {
      setErro('Não foi possível falar com o servidor. Ele está rodando?')
    }
  }, [banca, concurso])

  // Listas dinâmicas de banca e certame. 404 vira estado elegante (select só com "Todas/Todos").
  useEffect(() => {
    if (!usuario) return
    let ativo = true
    setCarregandoFiltros(true)
    setBancasIndisponiveis(false)
    setConcursosIndisponiveis(false)
    void Promise.allSettled([api.bancas(), api.concursos()]).then(([bancasResult, concursosResult]) => {
      if (!ativo) return
      if (bancasResult.status === 'fulfilled') {
        setBancas(bancasResult.value)
      } else {
        setBancas([])
        setBancasIndisponiveis(
          bancasResult.reason instanceof ApiError && bancasResult.reason.status === 404,
        )
      }
      if (concursosResult.status === 'fulfilled') {
        setConcursos(concursosResult.value)
      } else {
        setConcursos([])
        setConcursosIndisponiveis(
          concursosResult.reason instanceof ApiError && concursosResult.reason.status === 404,
        )
      }
      setCarregandoFiltros(false)
    })
    return () => {
      ativo = false
    }
  }, [usuario])

  useEffect(() => {
    if (!usuario) return
    void carregarPainel()
  }, [carregarPainel, usuario])

  useEffect(() => {
    setMaisAberto(false)
  }, [aba])

  useEffect(() => {
    if (typeof window === 'undefined' || window.scrollY <= 0) return
    const reduzir = window.matchMedia?.('(prefers-reduced-motion: reduce)')?.matches
    window.scrollTo({ top: 0, behavior: reduzir ? 'auto' : 'smooth' })
  }, [aba])

  function resetSessao() {
    setFase('inicio')
    setSessao([])
    setResposta(null)
    setEscolhida(null)
    setErro(null)
  }

  /** Troca a banca: zera filtros e sessão, porque o universo de questões muda. */
  function trocarBanca(valor: string) {
    setBanca(valor)
    setMateria('')
    setAssunto('')
    resetSessao()
  }

  /** Troca o certame alvo: zera filtros e sessão, porque o universo de questões muda. */
  function trocarConcurso(id: string) {
    setConcurso(id)
    setMateria('')
    setAssunto('')
    resetSessao()
  }

  /** Atalho da aba Certames: monta o simulado já com o certame escolhido. */
  function simularCertame(id: string) {
    setConcurso(id)
    setBanca('TODAS')
    trocarAba('simulado')
  }

  function estudarCertame(id: string, extra?: { materia?: string; assunto?: string }) {
    setConcurso(id)
    setBanca('TODAS')
    setMateria(extra?.materia ?? '')
    setAssunto(extra?.assunto ?? '')
    resetSessao()
    trocarAba('treino')
  }

  /** Questões marcadas como "tive dúvida" na sessão atual (estado do botão). */
  const [duvidas, setDuvidas] = useState<Set<number>>(() => new Set())

  function carregarDuvidas(qs: Question[]) {
    setDuvidas(new Set())
    if (qs.length === 0) return
    api
      .duvidasDasQuestoes(qs.map((q) => q.id))
      .then((r) => setDuvidas(new Set(r.ids)))
      .catch(() => undefined)
  }

  function alternarDuvida(id: number, duvida: boolean) {
    setDuvidas((atual) => {
      const novo = new Set(atual)
      if (duvida) novo.add(id)
      else novo.delete(id)
      return novo
    })
    api.marcarDuvida(id, duvida).catch(() => {
      setDuvidas((atual) => {
        const novo = new Set(atual)
        if (duvida) novo.delete(id)
        else novo.add(id)
        return novo
      })
    })
  }

  /** Modo Revisão: começa uma sessão com as questões escolhidas para refazer. */
  function refazerQuestoes(qs: Question[]) {
    setSessao(qs)
    setIndice(0)
    setAcertos(0)
    setResposta(null)
    setEscolhida(null)
    setErro(null)
    carregarDuvidas(qs)
    setFase('estudando')
    trocarAba('treino')
  }

  /** Atalho do edital verticalizado e do painel Hoje: abre as questões do tópico. */
  function praticarTopico(certame: string, materia: string, assunto: string) {
    estudarCertame(certame, { materia, assunto })
  }

  const certamesAtivos = useMemo(() => certamesDaAssinatura(assinatura), [assinatura])
  const concursosVisiveis = useMemo(() => {
    // Vazio = FREE/sem escopo: mantém o comportamento anterior.
    if (certamesAtivos.length === 0) return concursos
    return concursos.filter(
      (concurso) => concurso.id === 'TODOS' || certamesAtivos.includes(concurso.id),
    )
  }, [concursos, certamesAtivos])
  const tutorIa = assinatura ? tutorIaDaAssinatura(assinatura) : undefined

  // Se a assinatura carregou depois do usuário já ter escolhido um filtro fora do
  // escopo, volta para "Todos" em vez de deixar uma seleção que o backend recusaria.
  useEffect(() => {
    if (certamesAtivos.length === 0) return
    if (concurso !== 'TODOS' && !certamesAtivos.includes(concurso)) {
      setConcurso('TODOS')
      setMateria('')
      setAssunto('')
    }
  }, [certamesAtivos, concurso])

  const materias = useMemo(() => [...new Set(topico.map((t) => t.materia))].sort(), [topico])
  const assuntos = useMemo(
    () => [...new Set(topico.filter((t) => !materia || t.materia === materia).map((t) => t.assunto))].sort(),
    [topico, materia],
  )

  async function comecar() {
    setCarregando(true)
    setErro(null)
    setLimiteAtingido(null)
    try {
      const limite = modoTempo === 'livre' ? 50 : quantidade
      const qs = await api.questoes(
        banca,
        concurso,
        materia || undefined,
        assunto || undefined,
        limite,
      )
      if (qs.length === 0) {
        setErro('Nenhuma questão encontrada com esses filtros.')
        return
      }
      setSessao(qs)
      setIndice(0)
      setAcertos(0)
      setResposta(null)
      setEscolhida(null)
      carregarDuvidas(qs)
      setFase('estudando')
    } catch {
      setErro('Não foi possível carregar as questões.')
    } finally {
      setCarregando(false)
    }
  }

  const atual = sessao[indice]

  const responder = useCallback(
    async (alternativa: number) => {
      if (!atual || resposta) return
      setEscolhida(alternativa)
      try {
        const resultado = await api.responder(atual.id, alternativa)
        setResposta(resultado)
        setRestantesHoje(resultado.restantesHoje ?? null)
        if (resultado.acertou) setAcertos((n) => n + 1)
      } catch (e) {
        if (e instanceof ApiError && e.status === 429 && /limite/i.test(e.message)) {
          setLimiteAtingido(e.message)
        } else {
          setErro('Erro ao registrar a resposta.')
        }
        setEscolhida(null)
      }
    },
    [atual, resposta],
  )

  function proxima() {
    if (indice + 1 >= sessao.length) {
      setFase('fim')
      void carregarPainel()
      return
    }
    setIndice((n) => n + 1)
    setResposta(null)
    setEscolhida(null)
  }

  useEffect(() => {
    if (fase !== 'estudando' || resposta) return
    function aoTeclar(evento: KeyboardEvent) {
      const alvo = evento.target as HTMLElement | null
      if (
        alvo &&
        (alvo.isContentEditable || ['INPUT', 'TEXTAREA', 'SELECT'].includes(alvo.tagName))
      ) {
        return
      }
      if (evento.metaKey || evento.ctrlKey || evento.altKey) return
      const tecla = evento.key.toUpperCase()
      const posicao = LETRAS.indexOf(tecla)
      if (posicao >= 0 && atual && posicao < atual.alternativas.length) {
        void responder(posicao)
      }
    }
    window.addEventListener('keydown', aoTeclar)
    return () => window.removeEventListener('keydown', aoTeclar)
  }, [fase, resposta, atual, responder])

  if (checandoSessao) {
    return (
      <div className="flex min-h-dvh items-center justify-center bg-canvas px-4 text-sm text-ink-500">
        Abrindo sua conta…
      </div>
    )
  }

  function abrirAuth(modo: 'login' | 'cadastro', intent?: 'planos') {
    setModoAuth(modo)
    setIntentAuth(intent ?? null)
    window.history.pushState({ t: 'auth' }, '', enderecoLimpo())
    setMostrarAuth(true)
  }

  // visitante: site aberto (landing, prática grátis e planos) com login sob demanda
  if (!usuario) {
    if (mostrarAuth) {
      return (
        <>
          <AuthScreen
            modoInicial={modoAuth}
            onAutenticado={onAutenticado}
            onVoltar={() => window.history.back()}
          />
          <CentralAjuda />
          <AvisoCookies />
        </>
      )
    }
    return (
      <div className="flex min-h-dvh flex-col bg-canvas">
        <SiteHeader
          atual={paginaPublica}
          onNavegar={trocarPaginaPublica}
          onEntrar={() => abrirAuth('login')}
          onCriarConta={() => abrirAuth('cadastro')}
        />
        <main id="conteudo" className="flex-1">
          {paginaPublica === 'inicio' ? (
            <Landing onNavegar={trocarPaginaPublica} onCriarConta={() => abrirAuth('cadastro')} />
          ) : null}
          {paginaPublica === 'pratica' ? (
            <PraticaGratis onNavegar={trocarPaginaPublica} onCriarConta={() => abrirAuth('cadastro')} />
          ) : null}
          {paginaPublica === 'planos' ? (
            <div className="mx-auto w-full max-w-4xl px-4 py-8 sm:px-6 sm:py-12">
              <Suspense fallback={<LoadingState label="Carregando planos…" />}>
                <Planos
                  anonimo
                  onAssinar={() => abrirAuth('cadastro', 'planos')}
                  onCriarConta={() => abrirAuth('cadastro')}
                />
              </Suspense>
            </div>
          ) : null}
        </main>
        <SiteFooter />
        <CentralAjuda />
        <AvisoCookies />
        <Novidades usuario={null} voltando={voltandoAoSite} onEntrar={() => abrirAuth('login')} />
      </div>
    )
  }

  const rotuloAtual = ABAS.find((item) => item.id === aba)?.rotulo ?? 'QB Concurso'

  return (
    <div className="min-h-dvh bg-canvas">
      <a href="#conteudo" className="qb-skip-link">
        Pular para o conteúdo
      </a>

      <AppHeader
        usuario={usuario}
        desempenho={desempenho}
        assinatura={assinatura}
        aba={aba}
        onAba={trocarAba}
        onSair={() => void sair()}
      />

      <main
        id="conteudo"
        tabIndex={-1}
        className={`qb-main focus:outline-none ${aba === 'treino' ? 'max-w-4xl' : 'max-w-6xl'}`}
      >
        <p className="sr-only" aria-live="polite">
          {rotuloAtual}
        </p>

        {erro ? <ErrorBanner className="mb-4">{erro}</ErrorBanner> : null}

        {retornoPagamento ? (
          <div
            role="status"
            className={`qb-card mb-4 flex items-start justify-between gap-3 p-4 text-sm ${
              retornoPagamento === 'liberado'
                ? 'border-ok-300 bg-ok-50 text-ok-700'
                : 'text-ink-800'
            }`}
          >
            <p>
              {retornoPagamento === 'aguardando'
                ? 'Pagamento recebido pelo PagBank. Estamos aguardando a confirmação para liberar seu plano — isso costuma levar poucos segundos.'
                : retornoPagamento === 'liberado'
                  ? `Plano ${assinatura?.plano.nome ?? ''} liberado. Bons estudos!`
                  : retornoPagamento === 'demorando'
                    ? 'A confirmação do pagamento ainda não chegou. Pix e cartão podem levar alguns minutos; o plano é liberado automaticamente assim que o PagBank confirmar. Se passar de 1 hora, fale com o suporte.'
                    : 'O pagamento foi cancelado e nada foi cobrado. Você pode tentar de novo na aba Planos.'}
            </p>
            {retornoPagamento !== 'aguardando' ? (
              <button
                type="button"
                className="qb-btn-ghost shrink-0 px-2 py-1 text-xs"
                onClick={() => setRetornoPagamento(null)}
              >
                Fechar
              </button>
            ) : null}
          </div>
        ) : null}

        {ABAS_COM_CARDS.includes(aba) ? faixaJurisprudencia('mb-5') : null}

        <Suspense fallback={<LoadingState label="Abrindo seção…" />}>
          {aba === 'fixacao' ? (
            <Fixacao
              banca={banca}
              concurso={concurso}
              tutorIa={tutorIa}
              tutorUso={assinatura?.tutorUso ?? null}
              onConhecerPlus={() => trocarAba('planos')}
            />
          ) : null}

          {aba === 'simulado' ? (
            <Simulado
              bancaInicial={banca}
              concursoInicial={concurso}
              bancas={bancas}
              concursos={concursosVisiveis}
            />
          ) : null}

          {aba === 'evolucao' ? (
            <Evolucao
              banca={banca}
              concurso={concurso}
              bancas={bancas}
              concursos={concursosVisiveis}
              topicos={topico}
              onBanca={trocarBanca}
              onConcurso={trocarConcurso}
            />
          ) : null}

          {aba === 'certames' ? (
            <Certames
              concursos={concursos}
              carregandoConcursos={carregandoFiltros}
              concursosIndisponiveis={concursosIndisponiveis}
              certamesContratados={certamesAtivos}
              onConhecerPlus={() => trocarAba('planos')}
              onEstudar={estudarCertame}
              onSimular={simularCertame}
            />
          ) : null}

          {aba === 'hoje' ? (
            <Hoje onIrEditais={() => trocarAba('editais')} onPraticar={praticarTopico} />
          ) : null}

          {aba === 'revisao' ? (
            <RevisaoQuestoes concursos={concursosVisiveis} onRefazer={refazerQuestoes} />
          ) : null}

          {aba === 'jurisprudencia' ? <Jurisprudencia estudoInicial={estudoInicial} /> : null}

          {aba === 'discursiva' ? <Discursiva onConhecerPlus={() => trocarAba('planos')} /> : null}

          {aba === 'editais' ? <Editais onPraticar={praticarTopico} onPlanoSalvo={() => undefined} /> : null}

          {aba === 'planos' ? <Planos onAssinaturaAtualizada={setAssinatura} /> : null}

          {aba === 'admin' && usuario.admin ? <Admin /> : null}

          {aba === 'conta' ? (
            <ContaSeguranca
              usuario={usuario}
              assinatura={assinatura}
              onAssinaturaAtualizada={setAssinatura}
              onIrPlanos={() => trocarAba('planos')}
              onUsuarioAtualizado={setUsuario}
              onSair={() => {
                localStorage.removeItem(TOKEN_LEGADO)
                setUsuario(null)
                setPaginaPublica('inicio')
              }}
            />
          ) : null}

          {aba === 'treino' && fase === 'inicio' && temPlano === false ? (
            <div className="qb-alert-info mb-4 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
              <p className="text-sm">
                <strong>Estude com um plano.</strong> Escolha o edital do seu concurso e receba um cronograma
                com as revisões no tempo certo.
              </p>
              <button type="button" className="qb-btn shrink-0" onClick={() => trocarAba('editais')}>
                Montar meu cronograma
              </button>
            </div>
          ) : null}

          {aba === 'treino' && fase === 'inicio' ? (
            <TreinoInicio
              bancas={bancas}
              concursos={concursosVisiveis}
              banca={banca}
              concurso={concurso}
              carregandoFiltros={carregandoFiltros}
              bancasIndisponiveis={bancasIndisponiveis}
              concursosIndisponiveis={concursosIndisponiveis}
              materias={materias}
              assuntos={assuntos}
              materia={materia}
              assunto={assunto}
              quantidade={quantidade}
              carregando={carregando}
              onBanca={trocarBanca}
              onConcurso={trocarConcurso}
              onMateria={(valor) => {
                setMateria(valor)
                setAssunto('')
              }}
              onAssunto={setAssunto}
              onQuantidade={setQuantidade}
              modoTempo={modoTempo}
              duracaoSessao={duracaoSessao}
              onModoTempo={setModoTempo}
              onDuracaoSessao={setDuracaoSessao}
              onComecar={comecar}
              totalQuestoes={topico.reduce((soma, t) => soma + t.total, 0)}
            />
          ) : null}

          {aba === 'treino' && fase !== 'estudando' ? faixaJurisprudencia('mt-6') : null}

          {aba === 'treino' && fase === 'estudando' ? (
            <AvisoLimiteFree
              restantes={restantesHoje}
              bloqueio={limiteAtingido}
              onVerPlanos={() => trocarAba('planos')}
            />
          ) : null}

          {aba === 'treino' && fase === 'estudando' && atual ? (
            <EstudoQuestao
              questao={atual}
              indice={indice}
              total={sessao.length}
              resposta={resposta}
              escolhida={escolhida}
              onResponder={responder}
              onProxima={proxima}
              modoTempo={modoTempo}
              duracaoSessao={duracaoSessao}
              onConcluirTempo={() => setFase('fim')}
              duvida={duvidas.has(atual.id)}
              onDuvida={(valor) => alternarDuvida(atual.id, valor)}
            />
          ) : null}

          {aba === 'treino' && fase === 'fim' ? (
            <FimSessao
              acertos={acertos}
              total={sessao.length}
              onNova={() => {
                setFase('inicio')
                setSessao([])
              }}
            />
          ) : null}
        </Suspense>
      </main>

      <MobileTabBar
        aba={aba}
        onAba={trocarAba}
        onMais={() => setMaisAberto((valor) => !valor)}
        maisAberto={maisAberto}
      />

      <MaisSheet
        aberto={maisAberto}
        onClose={() => setMaisAberto(false)}
        usuario={usuario}
        assinatura={assinatura}
        aba={aba}
        onAba={trocarAba}
        onSair={() => void sair()}
      />
      <div className="pb-20 md:pb-0">
        <SiteFooter />
      </div>
      <CentralAjuda usuario={usuario} acimaDaNavInferior />
      <AvisoCookies />
      <Novidades usuario={usuario} />
    </div>
  )
}

/**
 * Aviso do plano gratuito: a partir de 5 restantes no dia, e o bloqueio (429) com o caminho
 * para os planos — antes o aluno via só "Erro ao registrar a resposta".
 */
function AvisoLimiteFree({
  restantes,
  bloqueio,
  onVerPlanos,
}: {
  restantes: number | null
  bloqueio: string | null
  onVerPlanos: () => void
}) {
  if (!bloqueio && (restantes === null || restantes > 5)) return null
  const texto = bloqueio
    ? bloqueio
    : restantes === 0
      ? 'Você usou as questões de hoje do plano gratuito. Amanhã libera de novo — ou assine para seguir sem limite.'
      : `Resta${restantes === 1 ? '' : 'm'} ${restantes} ${restantes === 1 ? 'questão' : 'questões'} hoje no plano gratuito.`
  return (
    <InfoBanner className="mb-4">
      <span>{texto}</span>{' '}
      <button type="button" className="font-semibold text-brand-700 underline underline-offset-2" onClick={onVerPlanos}>
        Ver planos
      </button>
    </InfoBanner>
  )
}
