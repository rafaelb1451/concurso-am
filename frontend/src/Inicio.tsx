import { useEffect, useMemo, useState, type ReactNode } from 'react'
import { ArrowRight, Check } from 'lucide-react'
import { api, type CertamePublico, type Plano, type ResumoBanco } from './api'
import { ErrorBanner, Skeleton } from './ui'
import type { PaginaPublica } from './SiteHeader'

/**
 * Página inicial aberta.
 *
 * Identidade: a folha de prova. O herói é uma questão real da FGV (PC-AM 2022) que o visitante
 * marca como numa folha de respostas e vê o gabarito comentado — a experiência do produto, não
 * uma promessa sobre ela. O resto da página é quieto: certames reais vindos da API, como funciona,
 * planos e dúvidas.
 */

const LETRAS = ['A', 'B', 'C', 'D', 'E']

const AMOSTRA = {
  origem: 'PC-AM 2022 · FGV · Delegado de Polícia',
  enunciado:
    'O princípio da insignificância é admitido na doutrina e na jurisprudência em relação ao delito de',
  alternativas: ['descaminho.', 'uso de documento falso.', 'supressão de documento.', 'roubo simples.', 'contrabando.'],
  correta: 0,
  comentario:
    'STF e STJ admitem a insignificância no descaminho quando o tributo iludido não passa do patamar que a Fazenda usa para não executar seus créditos. No contrabando ela é afastada, porque o bem protegido inclui saúde e segurança públicas; nos crimes contra a fé pública e no roubo, também não se aplica.',
}

type Grupo = { titulo: string; teste: (id: string) => boolean }
const GRUPOS: Grupo[] = [
  { titulo: 'Segurança pública', teste: (id) => /^(PM|PC|PF|PRF|CBM|POLITEC|SSP)(-|$)/.test(id) },
  { titulo: 'Saúde', teste: (id) => /^(SES|SUSAM|SAUDE|SESAU|SESPA)/.test(id) },
  { titulo: 'Educação', teste: (id) => id.startsWith('SEDUC') },
  { titulo: 'Fazenda e controle', teste: (id) => /^(SEFAZ|TCE)/.test(id) },
  { titulo: 'Justiça, Defensoria e Legislativo', teste: (id) => /^(TJ|DPE|PGE|ALE)/.test(id) },
  { titulo: 'Conselhos e autarquias', teste: () => true },
]

const fmt = (n: number) => n.toLocaleString('pt-BR')
const reais = (centavos: number) => (centavos / 100).toFixed(2).replace('.', ',')

export default function Inicio({
  onNavegar,
  onCriarConta,
}: {
  onNavegar: (pagina: PaginaPublica) => void
  onCriarConta: () => void
}) {
  const [resumo, setResumo] = useState<ResumoBanco | null>(null)
  const [certames, setCertames] = useState<CertamePublico[] | null>(null)
  const [erroCertames, setErroCertames] = useState(false)
  const [tentativa, setTentativa] = useState(0)
  const [planos, setPlanos] = useState<Plano[]>([])

  useEffect(() => {
    let ativo = true
    setErroCertames(false)
    api.publicoCertames()
      .then((lista) => ativo && setCertames(lista))
      .catch(() => ativo && setErroCertames(true))
    api.publicoResumo()
      .then((r) => ativo && setResumo(r))
      .catch(() => ativo && setResumo(null))
    api.planos()
      .then((lista) => ativo && setPlanos(lista))
      .catch(() => ativo && setPlanos([]))
    return () => {
      ativo = false
    }
  }, [tentativa])

  const porGrupo = useMemo(() => {
    const restantes = [...(certames ?? [])]
    return GRUPOS.map((g) => {
      const itens = restantes.filter((c) => g.teste(c.id))
      for (const c of itens) restantes.splice(restantes.indexOf(c), 1)
      return { ...g, itens }
    }).filter((g) => g.itens.length > 0)
  }, [certames])

  const basico = planos.find((p) => p.codigo === 'BASICO')
  const plus = planos.find((p) => p.codigo === 'PLUS')

  return (
    <div>
      {/* ------------------------------------------------------------ herói */}
      <section className="border-b border-ink-200 bg-surface">
        <div className="qb-container grid items-center gap-10 py-10 sm:py-14 lg:grid-cols-[1.05fr_1fr] lg:gap-14 lg:py-20">
          <div className="max-w-xl">
            <h1 className="qb-display text-[38px] leading-[1.02] text-brand-900 sm:text-[52px] lg:text-[60px]">
              Treine com a prova que você vai fazer.
            </h1>
            <p className="mt-5 max-w-lg text-[16px] leading-relaxed text-ink-600 sm:text-[17px]">
              Edital verticalizado, cronograma do seu tamanho com revisões programadas e questões de
              provas oficiais e autorais, comentadas com o artigo de lei que resolve. Simulados no formato da
              banca e um modo de revisão para refazer o que você errou.
            </p>
            <div className="mt-7 flex flex-col gap-2.5 sm:flex-row sm:gap-3">
              <button type="button" onClick={() => onNavegar('pratica')} className="qb-btn min-h-12 px-6 text-[15px]">
                Resolver 10 questões grátis
              </button>
              <button type="button" onClick={onCriarConta} className="qb-btn-ghost min-h-12 px-6 text-[15px]">
                Criar conta
              </button>
            </div>
            <p className="mt-3 text-[13px] text-ink-500">Sem cartão. A prática grátis não pede cadastro.</p>

            <dl className="mt-9 grid max-w-md grid-cols-3 divide-x divide-ink-200 border-y border-ink-200">
              <Numero valor={resumo ? fmt(resumo.questoes) : null} rotulo="questões" />
              <Numero valor={resumo ? fmt(resumo.provasOficiais) : null} rotulo="de provas oficiais" />
              <Numero valor={certames ? String(certames.length) : null} rotulo="certames" />
            </dl>
          </div>

          <FolhaDeProva />
        </div>
      </section>

      {/* ------------------------------------------------------------ certames */}
      <section id="certames" className="qb-container py-14 sm:py-16">
        <div className="max-w-2xl">
          <h2 className="qb-display text-[28px] leading-tight text-brand-900 sm:text-[34px]">
            Escolha o seu certame
          </h2>
          <p className="mt-2 text-[15px] leading-relaxed text-ink-600">
            Cada certame tem as matérias do edital, questões no estilo da banca e material de estudo.
            Os números abaixo são os do banco hoje; a mesma questão pode servir a mais de um certame.
          </p>
        </div>

        {erroCertames ? (
          <ErrorBanner className="mt-6" onRetry={() => setTentativa((n) => n + 1)}>
            Não foi possível carregar os certames agora.
          </ErrorBanner>
        ) : certames === null ? (
          <div className="mt-8 grid gap-6 md:grid-cols-2" aria-hidden="true">
            {Array.from({ length: 4 }, (_, i) => (
              <Skeleton key={i} className="h-40 w-full rounded-[14px]" />
            ))}
          </div>
        ) : (
          <div className="mt-8 grid gap-x-10 gap-y-9 md:grid-cols-2">
            {porGrupo.map((g) => (
              <div key={g.titulo}>
                <h3 className="border-b-2 border-brand-900 pb-2 text-[17px] font-bold text-brand-900">{g.titulo}</h3>
                <ul className="divide-y divide-ink-200">
                  {g.itens.map((c) => (
                    <li key={c.id} className="flex items-baseline justify-between gap-3 py-2.5">
                      <span className="min-w-0">
                        <span className="font-semibold text-ink-900">{c.id}</span>
                        {c.banca ? <span className="ml-2 text-[13px] text-ink-500">{c.banca}</span> : null}
                      </span>
                      <span className="shrink-0 text-[13px] tabular-nums text-ink-600">
                        {fmt(c.questoes)} questões
                        {c.materiais > 0 ? <span className="text-ink-400"> / {c.materiais} materiais</span> : null}
                      </span>
                    </li>
                  ))}
                </ul>
              </div>
            ))}
          </div>
        )}
      </section>

      {/* ------------------------------------------------------------ como funciona */}
      <section className="border-y border-ink-200 bg-surface">
        <div className="qb-container py-14 sm:py-16">
          <h2 className="qb-display text-[28px] leading-tight text-brand-900 sm:text-[34px]">Como funciona</h2>
          <ol className="mt-8 grid gap-8 md:grid-cols-4 md:gap-6">
            <Passo n={1} titulo="Escolha o edital" texto="O conteúdo do seu concurso matéria a matéria, tópico a tópico, na ordem em que a banca cobra." />
            <Passo n={2} titulo="Receba o cronograma" texto="Diga quanto tempo tem por dia. O QB distribui os tópicos e encaixa as revisões de 1, 7 e 30 dias." />
            <Passo n={3} titulo="Resolva e confira" texto="Errou? O comentário explica o gabarito com o artigo de lei ou a regra que resolve a questão." />
            <Passo n={4} titulo="Revise e simule" texto="Refaça o que errou ou marcou como dúvida e faça a prova cronometrada no formato da banca." />
          </ol>
        </div>
      </section>

      {/* ------------------------------------------------------------ o que é (conteúdo editorial aberto) */}
      <section id="sobre-o-qb" className="qb-container py-14 sm:py-16">
        <div className="mx-auto max-w-3xl space-y-4 text-[15.5px] leading-relaxed text-ink-700">
          <h2 className="qb-display text-[28px] leading-tight text-brand-900 sm:text-[34px] text-center">
            O que é o QB Concurso
          </h2>
          <p>
            O QB Concurso é uma plataforma de estudo para concursos públicos, feita em Manaus. QB vem de
            “Quebrando a Banca”: a ideia é treinar com o tipo de questão que a banca realmente cobra e entender,
            pela letra da lei, por que cada gabarito é o que é. O foco são os concursos do Amazonas e da Região
            Norte, como a <a className="qb-link" href="/editais/pm-am">Polícia Militar do Amazonas (Soldado PM)</a>{' '}
            e a <a className="qb-link" href="/editais/pc-am">Polícia Civil do Amazonas (Investigador, Escrivão e Delegado)</a>,
            e também carreiras federais, como PF e PRF, tribunais, defensorias, fazendas estaduais e secretarias de
            saúde e educação.
          </p>
          <h3 className="pt-2 text-center text-[19px] font-bold text-ink-900">Como funciona o estudo por questões comentadas</h3>
          <p>
            Estudar só lendo resumos dá a sensação de progresso, mas é resolvendo questões que você descobre o que
            realmente fixou. No QB, cada questão vem identificada como de <strong>prova oficial</strong> (com banca,
            ano e órgão) ou <strong>autoral</strong>, e depois da resposta traz o comentário com o fundamento: o
            artigo, o parágrafo ou o inciso que resolve o problema. O erro vira informação: as questões que você errou
            voltam no modo de revisão, e o cronograma encaixa revisões de 1, 7 e 30 dias para o que foi estudado.
            Quem tem conta também treina <strong>prova discursiva</strong>, com espelho de correção, e estuda{' '}
            <strong>jurisprudência</strong> por súmulas e teses dos tribunais superiores.
          </p>
          <p>
            Antes de praticar, você pode ler o conteúdo de cada disciplina. Os{' '}
            <a className="qb-link" href="/materiais">materiais de estudo</a> são abertos, sem cadastro, e resumem o
            que mais cai, com a norma de referência. Os{' '}
            <a className="qb-link" href="/editais">editais verticalizados</a> mostram, concurso por concurso, quais
            matérias e tópicos estudar e em que ordem. E as páginas de{' '}
            <a className="qb-link" href="/materias">matérias</a> explicam o que cada disciplina cobra, como a banca
            costuma perguntar e uma sugestão de como estudar.
          </p>
          <h3 className="pt-2 text-center text-[19px] font-bold text-ink-900">Quem responde pelo conteúdo</h3>
          <p>
            O conteúdo é redigido com apoio de ferramentas de inteligência artificial e conferido pela equipe, com
            responsável editorial e revisão jurídica identificados na página <a className="qb-link" href="/sobre">Sobre</a>.
            Nenhum texto garante aprovação, e nada aqui substitui a lei ou o edital. Para dúvidas, correções ou pedidos
            sobre dados pessoais, use a página de <a className="qb-link" href="/contato">contato</a>.
          </p>
          <p>
            Para começar sem criar conta, resolva as <button type="button" onClick={() => onNavegar('pratica')} className="qb-link">10 primeiras questões grátis</button>.
            A conta gratuita guarda o seu progresso e libera 10 questões por dia; os{' '}
            <a className="qb-link" href="/planos">planos pagos</a> tiram o limite.
          </p>
        </div>
      </section>

      {/* ------------------------------------------------------------ planos */}
      <section className="qb-container py-14 sm:py-16">
        <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <h2 className="qb-display text-[28px] leading-tight text-brand-900 sm:text-[34px]">Planos</h2>
            <p className="mt-2 text-[15px] text-ink-600">Comece grátis. Cancele quando quiser.</p>
          </div>
          <button type="button" onClick={() => onNavegar('planos')} className="qb-link text-[14px]">
            Comparar planos em detalhe
          </button>
        </div>

        <div className="mt-8 grid gap-4 md:grid-cols-3">
          <PlanoCard
            nome="Gratuito"
            preco="R$ 0"
            itens={['10 questões por dia com comentário', 'Edital verticalizado e cronograma', 'Modo de revisão e evolução', 'Jurisprudência e 2 discursivas por semana']}
            acao="Criar conta grátis"
            onAcao={onCriarConta}
          />
          {basico ? (
            <PlanoCard
              nome={basico.nome}
              preco={`R$ ${reais(basico.valorCentavos)}`}
              periodo="/mês"
              itens={['Questões sem limite', '1 certame com material e simulados', 'PDF e mapa mental dos materiais', 'Discursivas sem limite de envios']}
              acao="Assinar o Básico"
              onAcao={onCriarConta}
            />
          ) : null}
          {plus ? (
            <PlanoCard
              destaque
              nome={plus.nome}
              preco={`R$ ${reais(plus.valorCentavos)}`}
              periodo="/mês"
              itens={['Tudo do Básico', 'Até 3 certames', 'Tutor de IA com cota diária', 'Correção de discursiva por IA']}
              acao="Assinar o Plus"
              onAcao={onCriarConta}
            />
          ) : null}
        </div>
        <p className="mt-4 text-[13px] text-ink-500">
          Pagamento por Pix ou cartão, processado pelo PagBank. Arrependimento em até 7 dias com
          reembolso integral.
        </p>
      </section>

      {/* ------------------------------------------------------------ dúvidas */}
      <section className="border-t border-ink-200 bg-surface">
        <div className="qb-container grid gap-10 py-14 sm:py-16 lg:grid-cols-[1fr_2fr]">
          <h2 className="qb-display text-[28px] leading-tight text-brand-900 sm:text-[34px]">Dúvidas frequentes</h2>
          <div className="divide-y divide-ink-200 border-y border-ink-200">
            <Pergunta pergunta="As questões são de provas reais?">
              Há dos dois tipos. As de prova vêm de cadernos oficiais, com banca, ano, órgão e cargo
              identificados. As autorais, que hoje são a maior parte do banco, são escritas no estilo da banca,
              aparecem marcadas como “Autoral” e trazem o fundamento.
            </Pergunta>
            <Pergunta pergunta="O que o plano gratuito inclui?">
              10 questões por dia com gabarito e comentário, em qualquer certame, e o acompanhamento
              da sua evolução. Sem cartão.
            </Pergunta>
            <Pergunta pergunta="Como funciona o tutor de IA?">
              No Plus, o tutor responde sobre a questão que está na tela, com foco na letra da lei. Ele
              pode errar: o comentário e o fundamento continuam sendo a referência.
            </Pergunta>
            <Pergunta pergunta="Posso cancelar e pedir reembolso?">
              Pode. Em até 7 dias do pagamento o reembolso é integral. Depois disso, o cancelamento
              interrompe as próximas cobranças e o acesso segue até o fim do período pago.
            </Pergunta>
            <Pergunta pergunta="Encontrei um erro numa questão. E agora?">
              Use “Reportar erro” logo abaixo do comentário. A questão entra na fila de revisão.
            </Pergunta>
          </div>
        </div>
      </section>

      {/* ------------------------------------------------------------ chamada final */}
      <section className="bg-brand-900 text-white">
        <div className="qb-container flex flex-col gap-6 py-12 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <h2 className="qb-display text-[26px] leading-tight sm:text-[30px]">Faça as primeiras 10 agora.</h2>
            <p className="mt-1.5 text-[15px] text-brand-200">Sem cadastro. Se gostar, a conta guarda o seu progresso.</p>
          </div>
          <button
            type="button"
            onClick={() => onNavegar('pratica')}
            className="qb-btn-accent min-h-12 shrink-0 px-6 text-[15px]"
          >
            Começar a prática
            <ArrowRight className="h-4 w-4" aria-hidden="true" />
          </button>
        </div>
      </section>
    </div>
  )
}

/** Questão real marcada como numa folha de respostas: a marca preenche a bolha e revela o gabarito. */
function FolhaDeProva() {
  const [marcada, setMarcada] = useState<number | null>(null)
  const respondeu = marcada !== null
  const acertou = marcada === AMOSTRA.correta

  return (
    <figure className="qb-folha relative mx-auto w-full max-w-[520px]" aria-label="Exemplo de questão comentada">
      <div className="rounded-[14px] border border-ink-300 bg-white p-5 shadow-pop sm:p-7">
        <figcaption className="flex items-center justify-between gap-3 border-b border-dashed border-ink-300 pb-3 text-[12px] text-ink-500">
          <span>{AMOSTRA.origem}</span>
          <span className="font-semibold text-ink-700">Questão 1</span>
        </figcaption>
        <p className="mt-4 text-[15.5px] leading-relaxed text-ink-900">{AMOSTRA.enunciado}</p>

        <ul className="mt-4 space-y-1.5" role="radiogroup" aria-label="Alternativas">
          {AMOSTRA.alternativas.map((alt, i) => {
            const certa = respondeu && i === AMOSTRA.correta
            const errada = respondeu && i === marcada && !acertou
            return (
              <li key={alt}>
                <button
                  type="button"
                  role="radio"
                  aria-checked={marcada === i}
                  disabled={respondeu}
                  onClick={() => setMarcada(i)}
                  className={`group flex w-full items-center gap-3 rounded-lg px-2 py-1.5 text-left text-[15px] transition-colors ${
                    respondeu ? 'cursor-default' : 'hover:bg-brand-50'
                  } ${certa ? 'bg-ok-50' : ''} ${errada ? 'bg-err-50' : ''}`}
                >
                  <span
                    aria-hidden="true"
                    className={`qb-bolha ${marcada === i ? 'qb-bolha-marcada' : ''} ${certa ? 'qb-bolha-certa' : ''} ${errada ? 'qb-bolha-errada' : ''}`}
                  >
                    {LETRAS[i]}
                  </span>
                  <span className="text-ink-800">{alt}</span>
                </button>
              </li>
            )
          })}
        </ul>

        <div aria-live="polite">
          {respondeu ? (
            <div className="mt-5 border-t border-ink-200 pt-4">
              <p className={`flex items-center gap-1.5 text-[14px] font-bold ${acertou ? 'text-ok-700' : 'text-err-700'}`}>
                {acertou ? <Check className="h-4 w-4" aria-hidden="true" /> : null}
                {acertou ? 'Você acertou.' : `Gabarito: ${LETRAS[AMOSTRA.correta]}.`}
              </p>
              <p className="mt-2 text-[14px] leading-relaxed text-ink-700">{AMOSTRA.comentario}</p>
              <button type="button" onClick={() => setMarcada(null)} className="qb-link mt-3 text-[13px]">
                Marcar de novo
              </button>
            </div>
          ) : (
            <p className="mt-5 border-t border-ink-200 pt-4 text-[13px] text-ink-500">
              Marque uma alternativa para ver o gabarito comentado.
            </p>
          )}
        </div>
      </div>
    </figure>
  )
}

function Numero({ valor, rotulo }: { valor: string | null; rotulo: string }) {
  return (
    <div className="px-3 py-3 first:pl-0">
      <dd className="qb-display text-[24px] leading-none tabular-nums text-brand-900">
        {valor ?? <Skeleton className="inline-block h-6 w-14 align-middle" />}
      </dd>
      <dt className="mt-1 text-[12px] text-ink-500">{rotulo}</dt>
    </div>
  )
}

function Passo({ n, titulo, texto }: { n: number; titulo: string; texto: string }) {
  return (
    <li>
      <span className="qb-bolha qb-bolha-marcada" aria-hidden="true">
        {n}
      </span>
      <h3 className="mt-3 text-[17px] font-bold text-ink-900">{titulo}</h3>
      <p className="mt-1 text-[14.5px] leading-relaxed text-ink-600">{texto}</p>
    </li>
  )
}

function PlanoCard({
  nome,
  preco,
  periodo,
  itens,
  acao,
  onAcao,
  destaque = false,
}: {
  nome: string
  preco: string
  periodo?: string
  itens: string[]
  acao: string
  onAcao: () => void
  destaque?: boolean
}) {
  return (
    <div
      className={`flex flex-col rounded-[14px] border bg-surface p-6 ${
        destaque ? 'border-brand-700 ring-1 ring-brand-700' : 'border-ink-200'
      }`}
    >
      <div className="flex items-center justify-between gap-2">
        <h3 className="text-[17px] font-bold text-ink-900">{nome}</h3>
        {destaque ? <span className="qb-chip bg-accent-100 text-accent-800">Inclui o tutor</span> : null}
      </div>
      <p className="mt-3">
        <span className="qb-display text-[34px] leading-none text-brand-900">{preco}</span>
        {periodo ? <span className="ml-1 text-[14px] text-ink-500">{periodo}</span> : null}
      </p>
      <ul className="mt-5 flex-1 space-y-2 text-[14.5px] text-ink-700">
        {itens.map((item) => (
          <li key={item} className="flex gap-2">
            <Check className="mt-0.5 h-4 w-4 shrink-0 text-brand-600" aria-hidden="true" />
            {item}
          </li>
        ))}
      </ul>
      <button type="button" onClick={onAcao} className={`${destaque ? 'qb-btn' : 'qb-btn-ghost'} mt-6 w-full`}>
        {acao}
      </button>
    </div>
  )
}

function Pergunta({ pergunta, children }: { pergunta: string; children: ReactNode }) {
  return (
    <details className="group py-4">
      <summary className="flex cursor-pointer list-none items-center justify-between gap-4 text-[16px] font-semibold text-ink-900">
        {pergunta}
        <span aria-hidden="true" className="text-xl leading-none text-brand-600 transition-transform group-open:rotate-45">
          +
        </span>
      </summary>
      <p className="mt-2 max-w-2xl text-[15px] leading-relaxed text-ink-600">{children}</p>
    </details>
  )
}
