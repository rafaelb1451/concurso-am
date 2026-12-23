import { useEffect, useId, useMemo, useRef, useState, type FormEvent, type RefObject } from 'react'
import { ChevronDown, LifeBuoy, Mail, Search, Send } from 'lucide-react'
import Sheet from './Sheet'
import { api, ApiError, type SuporteInfo } from './api'

/** Usado quando o servidor não informa o e-mail do suporte (mesmo endereço do rodapé). */
export const EMAIL_SUPORTE_PADRAO = 'contato@qbconcurso.com.br'

const MAX_ASSUNTO = 120
const MAX_MENSAGEM = 4000

export interface Pergunta {
  tema: string
  pergunta: string
  resposta: string
}

/** Dúvidas frequentes. Texto curto, no vocabulário das abas do app. */
export const PERGUNTAS: Pergunta[] = [
  {
    tema: 'Primeiros passos',
    pergunta: 'Preciso criar conta para usar?',
    resposta:
      'Não para experimentar: na Prática grátis você escolhe uma matéria e responde até 10 questões sem conta. Para o app completo (questões por banca, certame, matéria e assunto, simulado, revisão, evolução e plano de estudos) crie a conta com e-mail e senha ou com o Google.',
  },
  {
    tema: 'Primeiros passos',
    pergunta: 'Dá para instalar o QB no celular?',
    resposta:
      'Sim, sem loja de aplicativos. No Android (Chrome), abra qbconcurso.com.br, toque no menu ⋮ e em "Instalar app" ou "Adicionar à tela inicial". No iPhone (Safari), toque em Compartilhar e depois em "Adicionar à Tela de Início". O ícone do QB aparece com os outros apps e abre em tela cheia, já logado.',
  },
  {
    tema: 'Abas do app',
    pergunta: 'Para que serve a aba Hoje?',
    resposta:
      'É o seu painel do dia: as tarefas do cronograma (teoria, questões e revisões) calculadas a partir do plano de estudos, do edital e do que você já marcou como estudado. Quem tem plano abre o app direto nela; para mudar horas, dias ou matérias use "Ajustar plano".',
  },
  {
    tema: 'Abas do app',
    pergunta: 'Como monto uma sessão na aba Questões?',
    resposta:
      'Escolha certame, matéria, assunto e quantidade e comece. Cada questão mostra a procedência (prova oficial, com a banca, ou autoral), o gabarito e o comentário com o fundamento legal depois que você responde. Use "Tive dúvida" para guardar a questão no filtro Dúvida da Revisão.',
  },
  {
    tema: 'Abas do app',
    pergunta: 'O que é a Fixação e o tutor de IA?',
    resposta:
      'A Fixação é um treino focado numa matéria, com o tutor ao lado. O tutor responde sobre a questão que está na tela, com foco na letra da lei, e está disponível no plano Plus (com cota diária).',
  },
  {
    tema: 'Abas do app',
    pergunta: 'Como funciona o Simulado?',
    resposta:
      'É uma prova cronometrada no formato do caderno da banca: você responde tudo e só vê a correção no fim, com o resultado por matéria. Na conta grátis, cada questão respondida no simulado entra nas 10 do dia.',
  },
  {
    tema: 'Abas do app',
    pergunta: 'O que aparece na aba Revisão?',
    resposta:
      'As questões que você já respondeu, filtradas por "Errei" e "Acertei" (vale a última resposta), "Tive dúvida" e "Já errei alguma vez", por certame e matéria. Dá para refazer até 50 de uma vez; acertar na nova tentativa tira a questão de "Errei", e o histórico continua guardado.',
  },
  {
    tema: 'Abas do app',
    pergunta: 'O que mostra a Evolução?',
    resposta:
      'Seu aproveitamento ao longo dos dias, o total respondido, os acertos por matéria e o tempo estudado (inclusive o registrado pelo Pomodoro).',
  },
  {
    tema: 'Abas do app',
    pergunta: 'Para que servem Editais e Certames?',
    resposta:
      'Em Editais você vê os concursos, o edital verticalizado em tópicos e marca o que já estudou. Em Certames ficam o material do edital e as questões por concurso-alvo (PM-AM, PC-AM, CREA-AM e outros com material publicado).',
  },
  {
    tema: 'Abas do app',
    pergunta: 'Como funciona o treino de discursiva?',
    resposta:
      'Na aba Discursiva você escolhe o certame (há temas para os certames com prova escrita que conhecemos), abre um tema de redação, questão discursiva ou situação-problema e escreve com contador de linhas (estimado em cerca de 90 caracteres por linha) e cronômetro opcional. Dá para salvar rascunho. Ao enviar, aparece o espelho: critérios com pesos, resposta-modelo, erros comuns e fundamento. Você se avalia por critério e acompanha a evolução. O espelho é autoral, não é o gabarito oficial da banca, e o formato de cada tema segue um edital de referência que o próximo pode mudar. No plano Gratuito são 2 envios por semana; no Básico e no Plus não há limite de envios, nos certames do seu plano. A correção por IA é do plano Plus e usa a cota diária do Tutor; ela só envia o seu texto ao provedor quando você clica. Seus textos são só seus e são apagados com a conta.',
  },
  {
    tema: 'Abas do app',
    pergunta: 'O que é a aba Jurisprudência?',
    resposta:
      'A aba abre com uma vitrine de flashcards sorteados, que passa sozinha (dá para pausar): toque num card para estudar o enunciado completo, testar a memória e ver outros da mesma matéria. Alguns cards também aparecem nas outras abas, como lembrete: tocar neles abre o enunciado aqui, e o X esconde os cards até você recarregar o app. Abaixo fica o acervo dos enunciados vigentes dos tribunais superiores que mais caem em concursos: súmulas e súmulas vinculantes (STF, STJ, TST, TSE e STM) e as teses de repercussão geral e de recursos repetitivos dos assuntos de maior incidência (penal, processual penal, constitucional, administrativo, ECA e consumidor). Vêm das fontes oficiais, separados por ano de aprovação, com link para a fonte de cada enunciado. Dá para filtrar por tribunal, tipo, matéria e ano e buscar no texto. Enunciados cancelados, revogados ou superados não aparecem.',
  },
  {
    tema: 'Plano de estudos',
    pergunta: 'Como funcionam o cronograma e a revisão espaçada?',
    resposta:
      'O cronograma é recalculado a cada dia a partir do seu plano: até 40% do tempo vai para revisões e o resto para blocos de tópico (60% teoria, 40% questões), em rodízio semanal ou em ciclo. Ao marcar um tópico como Estudado, o app agenda revisões para daqui a 1, 7 e 30 dias. O lembrete diário por e-mail é opcional e se liga no próprio plano.',
  },
  {
    tema: 'Planos e pagamento',
    pergunta: 'Qual é o limite do plano gratuito?',
    resposta:
      'O plano Free responde até 10 questões por dia (contadas no fuso de Brasília). Ao atingir o limite, o app avisa e você pode continuar no dia seguinte ou assinar um plano pago. O medidor de uso fica na aba Planos.',
  },
  {
    tema: 'Planos e pagamento',
    pergunta: 'Qual a diferença entre Básico e Plus?',
    resposta:
      'Os dois liberam questões ilimitadas. O Básico vale para 1 certame; o Plus, para até 3 certames e inclui o tutor de IA com cota diária e a correção de discursiva por IA. Os valores atualizados estão na aba Planos.',
  },
  {
    tema: 'Planos e pagamento',
    pergunta: 'Como pago? É seguro?',
    resposta:
      'O pagamento é feito na página do PagBank (checkout hospedado): o QB Concurso nunca vê o número do seu cartão. Aceitamos Pix (cobrança avulsa) e cartão de crédito (recorrente). O plano é liberado assim que o PagBank confirma o pagamento; no Pix isso costuma levar poucos minutos.',
  },
  {
    tema: 'Planos e pagamento',
    pergunta: 'Paguei e o plano não mudou. E agora?',
    resposta:
      'Aguarde alguns minutos e recarregue a página: a liberação depende da confirmação do PagBank. Se continuar como Free, fale com o suporte por aqui informando a data e a forma de pagamento.',
  },
  {
    tema: 'Planos e pagamento',
    pergunta: 'Como cancelo a assinatura?',
    resposta:
      'Na aba Planos, use "Cancelar assinatura". O acesso continua até o fim do período já pago.',
  },
  {
    tema: 'Questões',
    pergunta: 'Encontrei um erro numa questão. Como aviso?',
    resposta:
      'Use o botão "Reportar erro" logo abaixo do comentário da questão, escolha o tipo (gabarito, enunciado, alternativas, comentário, desatualizada ou outro) e descreva o problema. O reporte entra na fila de revisão da equipe.',
  },
  {
    tema: 'Questões',
    pergunta: 'Qual a diferença entre questão de prova e autoral?',
    resposta:
      'Questão de prova vem de caderno oficial, com banca, ano, órgão e cargo. Questão autoral, hoje a maior parte do banco, foi escrita no estilo da banca e sempre traz o fundamento (artigo de lei, súmula ou item do edital). A procedência aparece em todas as questões.',
  },
  {
    tema: 'Conta',
    pergunta: 'Entrei com o Google. Posso ter senha também?',
    resposta:
      'Pode. Em Conta, use "Criar uma senha" (o app pede para confirmar com o Google). Depois disso você entra pelos dois jeitos. Trocar a senha encerra as sessões abertas em outros aparelhos.',
  },
  {
    tema: 'Conta',
    pergunta: 'Esqueci a senha.',
    resposta:
      'Na tela de entrar, use "Esqueci minha senha": você recebe um link por e-mail para criar uma nova.',
  },
  {
    tema: 'Conta',
    pergunta: 'Como excluo minha conta ou baixo meus dados (LGPD)?',
    resposta:
      'Em Conta, "Exportar meus dados" baixa tudo o que guardamos sobre você. "Excluir conta" apaga a conta e o histórico; o app pede sua senha (ou uma nova confirmação do Google, se a conta for só Google). A exclusão não pode ser desfeita.',
  },
]

/** Minúsculas e sem acento, para "excluir" achar "Excluir" e "duvida" achar "dúvida". */
export function normalizar(texto: string): string {
  return texto.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase()
}

export function filtrarPerguntas(busca: string, lista: Pergunta[] = PERGUNTAS): Pergunta[] {
  const termos = normalizar(busca).split(/\s+/).filter(Boolean)
  if (termos.length === 0) return lista
  return lista.filter((p) => {
    const alvo = normalizar(`${p.tema} ${p.pergunta} ${p.resposta}`)
    return termos.every((t) => alvo.includes(t))
  })
}

type Aba = 'faq' | 'contato'

/**
 * Central de ajuda: botão flutuante "Ajuda" em todas as telas (visitante e aluno) que abre um
 * painel com as dúvidas frequentes (com busca) e o contato com o suporte por e-mail.
 */
export default function CentralAjuda({
  usuario,
  acimaDaNavInferior = false,
}: {
  usuario?: { nome: string; email: string } | null
  /** No app logado, o celular tem a barra de abas embaixo: o botão sobe para não cobri-la. */
  acimaDaNavInferior?: boolean
}) {
  const [aberto, setAberto] = useState(false)
  const [aba, setAba] = useState<Aba>('faq')
  const idBase = useId()
  const campoBusca = useRef<HTMLInputElement>(null)

  const posicao = acimaDaNavInferior
    ? 'bottom-[calc(5rem+env(safe-area-inset-bottom))] md:bottom-6'
    : 'bottom-[calc(1.25rem+env(safe-area-inset-bottom))] sm:bottom-6'

  return (
    <>
      <button
        type="button"
        onClick={() => setAberto(true)}
        aria-haspopup="dialog"
        aria-expanded={aberto}
        className={`fixed right-4 z-40 inline-flex min-h-11 items-center gap-2 rounded-full border border-accent-400/60 bg-brand-800 px-4 py-2.5 text-sm font-semibold text-white shadow-pop transition-colors hover:bg-brand-700 focus-visible:outline-none focus-visible:ring-4 focus-visible:ring-accent-400/50 print:hidden sm:right-6 ${posicao}`}
      >
        <LifeBuoy className="h-4 w-4 text-accent-300" aria-hidden="true" />
        Ajuda
      </button>

      <Sheet
        open={aberto}
        onClose={() => setAberto(false)}
        title="Central de ajuda"
        description="Dúvidas frequentes e contato com o suporte."
        icon={<LifeBuoy className="h-5 w-5" aria-hidden="true" />}
        initialFocus={campoBusca}
      >
        <div className="px-4 pt-4 sm:px-5">
          <div role="tablist" aria-label="Seções da ajuda" className="grid grid-cols-2 gap-1 rounded-xl bg-ink-100 p-1">
            {(
              [
                ['faq', 'Dúvidas frequentes'],
                ['contato', 'Falar com o suporte'],
              ] as const
            ).map(([id, rotulo]) => (
              <button
                key={id}
                type="button"
                role="tab"
                id={`${idBase}-tab-${id}`}
                aria-selected={aba === id}
                aria-controls={`${idBase}-painel-${id}`}
                onClick={() => setAba(id)}
                className={`min-h-10 rounded-lg px-2 text-[13px] font-semibold transition-colors ${
                  aba === id ? 'bg-surface text-brand-800 shadow-sm' : 'text-ink-600 hover:text-ink-900'
                }`}
              >
                {rotulo}
              </button>
            ))}
          </div>
        </div>

        <div
          role="tabpanel"
          id={`${idBase}-painel-${aba}`}
          aria-labelledby={`${idBase}-tab-${aba}`}
          className="px-4 pb-6 pt-4 sm:px-5"
        >
          {aba === 'faq' ? (
            <Faq campoBusca={campoBusca} onContato={() => setAba('contato')} />
          ) : (
            <Contato usuario={usuario ?? null} />
          )}
        </div>
      </Sheet>
    </>
  )
}

function Faq({
  onContato,
  campoBusca,
}: {
  onContato: () => void
  campoBusca: RefObject<HTMLInputElement | null>
}) {
  const [busca, setBusca] = useState('')
  const lista = useMemo(() => filtrarPerguntas(busca), [busca])
  const idBusca = useId()

  return (
    <div>
      <label htmlFor={idBusca} className="qb-label">
        Buscar nas dúvidas
      </label>
      <div className="relative">
        <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-ink-400" aria-hidden="true" />
        <input
          ref={campoBusca}
          id={idBusca}
          type="search"
          value={busca}
          onChange={(e) => setBusca(e.target.value)}
          placeholder="Ex.: Pix, limite, excluir conta"
          className="qb-input pl-9"
          autoComplete="off"
        />
      </div>
      <p className="sr-only" aria-live="polite">
        {lista.length === 1 ? '1 resultado' : `${lista.length} resultados`}
      </p>

      {lista.length === 0 ? (
        <div className="mt-4 rounded-xl border border-dashed border-ink-300 px-4 py-6 text-center text-sm text-ink-600">
          <p>Nada encontrado para “{busca.trim()}”.</p>
          <button type="button" onClick={onContato} className="qb-link mt-2 text-sm font-semibold">
            Pergunte ao suporte
          </button>
        </div>
      ) : (
        <ul className="mt-4 space-y-2">
          {lista.map((p) => (
            <li key={p.pergunta}>
              <details className="group rounded-xl border border-ink-200 bg-surface open:border-brand-200 open:bg-brand-50/40">
                <summary className="flex min-h-11 cursor-pointer list-none items-start gap-2 px-3.5 py-3 text-sm font-semibold text-ink-900 [&::-webkit-details-marker]:hidden">
                  <span className="min-w-0 flex-1">
                    <span className="block text-[11px] font-semibold uppercase tracking-wide text-accent-700">{p.tema}</span>
                    {p.pergunta}
                  </span>
                  <ChevronDown className="mt-4 h-4 w-4 shrink-0 text-ink-400 transition-transform group-open:rotate-180" aria-hidden="true" />
                </summary>
                <p className="px-3.5 pb-3.5 text-sm leading-relaxed text-ink-700">{p.resposta}</p>
              </details>
            </li>
          ))}
        </ul>
      )}

      <div className="mt-5 rounded-xl bg-ink-50 px-4 py-3 text-sm text-ink-700">
        Não achou a resposta?{' '}
        <button type="button" onClick={onContato} className="qb-link font-semibold">
          Fale com o suporte
        </button>
        .
      </div>
    </div>
  )
}

function Contato({ usuario }: { usuario: { nome: string; email: string } | null }) {
  const [info, setInfo] = useState<SuporteInfo | null>(null)
  const [email, setEmail] = useState(usuario?.email ?? '')
  const [assunto, setAssunto] = useState('')
  const [mensagem, setMensagem] = useState('')
  const [site, setSite] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState('')
  const [indisponivel, setIndisponivel] = useState(false)
  const [enviado, setEnviado] = useState(false)
  const id = useId()
  const sucesso = useRef<HTMLDivElement>(null)

  useEffect(() => {
    let ativo = true
    api
      .suporteInfo()
      .then((dados) => {
        if (!ativo) return
        setInfo(dados)
        if (!dados.envioDisponivel) setIndisponivel(true)
      })
      .catch(() => {
        if (ativo) setInfo({ envioDisponivel: true, email: null })
      })
    return () => {
      ativo = false
    }
  }, [])

  useEffect(() => {
    if (enviado) sucesso.current?.focus()
  }, [enviado])

  const destino = info?.email || EMAIL_SUPORTE_PADRAO
  const mailto = `mailto:${destino}?subject=${encodeURIComponent(assunto.trim() || 'Suporte QB Concurso')}${
    mensagem.trim() ? `&body=${encodeURIComponent(mensagem.trim())}` : ''
  }`

  async function enviar(evento: FormEvent) {
    evento.preventDefault()
    setErro('')
    const emailLimpo = email.trim()
    if (!/^[^@\s]+@[^@\s]+\.[^@\s]{2,}$/.test(emailLimpo)) {
      setErro('Informe um e-mail válido para receber a resposta.')
      return
    }
    if (assunto.trim().length < 3) {
      setErro('Escreva o assunto (pelo menos 3 caracteres).')
      return
    }
    if (mensagem.trim().length < 10) {
      setErro('Conte um pouco mais na mensagem (pelo menos 10 caracteres).')
      return
    }
    setEnviando(true)
    try {
      await api.suporteContato({
        nome: usuario?.nome,
        email: emailLimpo,
        assunto: assunto.trim(),
        mensagem: mensagem.trim(),
        site,
      })
      setEnviado(true)
    } catch (e) {
      if (e instanceof ApiError && e.status === 503) setIndisponivel(true)
      setErro(e instanceof Error ? e.message : 'Não foi possível enviar agora.')
    } finally {
      setEnviando(false)
    }
  }

  if (enviado) {
    return (
      <div ref={sucesso} tabIndex={-1} role="status" className="qb-alert-success flex-col outline-none">
        <strong>Mensagem enviada.</strong>
        <span className="font-normal">
          Respondemos no e-mail {email.trim()}, normalmente em até 2 dias úteis. Confira também a caixa de spam.
        </span>
      </div>
    )
  }

  return (
    <form onSubmit={(e) => void enviar(e)} noValidate className="space-y-4">
      {indisponivel ? (
        <div className="qb-alert-info flex-col">
          <span>O envio pelo site está indisponível no momento. Escreva direto para o suporte:</span>
          <a href={mailto} className="inline-flex items-center gap-2 font-semibold underline">
            <Mail className="h-4 w-4" aria-hidden="true" />
            {destino}
          </a>
        </div>
      ) : (
        <p className="text-sm text-ink-600">
          Conte o que aconteceu. A resposta chega no e-mail informado.
          {usuario ? ' Sua conta e seu plano vão junto, para agilizar o atendimento.' : ''}
        </p>
      )}

      <div>
        <label htmlFor={`${id}-email`} className="qb-label">
          Seu e-mail
        </label>
        <input
          id={`${id}-email`}
          type="email"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          autoComplete="email"
          required
          className="qb-input"
        />
      </div>

      <div>
        <label htmlFor={`${id}-assunto`} className="qb-label">
          Assunto
        </label>
        <input
          id={`${id}-assunto`}
          value={assunto}
          onChange={(e) => setAssunto(e.target.value)}
          maxLength={MAX_ASSUNTO}
          required
          placeholder="Ex.: pagamento, acesso, sugestão"
          className="qb-input"
        />
      </div>

      <div>
        <label htmlFor={`${id}-mensagem`} className="qb-label">
          Mensagem
        </label>
        <textarea
          id={`${id}-mensagem`}
          value={mensagem}
          onChange={(e) => setMensagem(e.target.value)}
          maxLength={MAX_MENSAGEM}
          required
          rows={6}
          aria-describedby={`${id}-contador`}
          className="qb-textarea"
        />
        <p id={`${id}-contador`} className="qb-hint">
          {mensagem.length}/{MAX_MENSAGEM} caracteres. Para erro numa questão, prefira “Reportar erro” na própria questão.
        </p>
      </div>

      {/* honeypot: invisível para pessoas e leitores de tela; robô que preenche é descartado */}
      <div aria-hidden="true" className="absolute -left-[9999px] h-px w-px overflow-hidden">
        <label htmlFor={`${id}-site`}>Site</label>
        <input id={`${id}-site`} tabIndex={-1} autoComplete="off" value={site} onChange={(e) => setSite(e.target.value)} />
      </div>

      {erro ? (
        <p role="alert" className="qb-alert-error">
          {erro}
        </p>
      ) : null}

      <div className="flex flex-wrap items-center gap-3">
        <button type="submit" disabled={enviando || indisponivel} className="qb-btn">
          <Send className="h-4 w-4" aria-hidden="true" />
          {enviando ? 'Enviando…' : 'Enviar mensagem'}
        </button>
        {!indisponivel ? (
          <a href={mailto} className="qb-link text-sm">
            ou escreva para {destino}
          </a>
        ) : null}
      </div>
    </form>
  )
}
