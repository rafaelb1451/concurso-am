import type { EventoFunil } from './funil'

const BASE = '/api'

/** Erro de API com o status HTTP, para o frontend tratar 404 com um estado próprio. */
export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

/**
 * A sessão do navegador vive num cookie HttpOnly (o script da página não enxerga o token).
 * O cabeçalho X-QB identifica as chamadas do próprio app (proteção contra CSRF no servidor).
 * O token antigo do localStorage, se ainda existir, é enviado uma vez: o servidor responde
 * gravando o cookie, e o App apaga a cópia local (migração sem deslogar ninguém).
 */
export const TOKEN_LEGADO = 'qb_token'

function cabecalhos(extra: Record<string, string> = {}): Record<string, string> {
  const legado = localStorage.getItem(TOKEN_LEGADO)
  return { 'X-QB': '1', ...(legado ? { Authorization: `Bearer ${legado}` } : {}), ...extra }
}

async function get<T>(url: string): Promise<T> {
  const response = await fetch(`${BASE}${url}`, { headers: cabecalhos(), credentials: 'same-origin' })
  if (!response.ok) {
    const corpo = (await response.json().catch(() => null)) as { message?: string } | null
    throw new ApiError(response.status, corpo?.message ?? `Falha ao buscar ${url}`)
  }
  return response.json() as Promise<T>
}

/**
 * Baixa um recurso binário autenticado (hoje: PDF do material).
 * Quando o servidor responde JSON em vez do PDF, a mensagem do corpo é
 * propagada para a UI exibir um erro amigável.
 */
async function getBlob(url: string, fallback: string): Promise<Blob> {
  const response = await fetch(`${BASE}${url}`, { headers: cabecalhos(), credentials: 'same-origin' })
  const tipo = response.headers?.get?.('content-type') ?? ''

  if (!response.ok) {
    const corpo = (await response.json().catch(() => null)) as { message?: string } | null
    throw new ApiError(response.status, corpo?.message ?? fallback)
  }

  if (
    tipo &&
    !/application\/pdf/i.test(tipo) &&
    !/application\/octet-stream/i.test(tipo)
  ) {
    const corpo = /json/i.test(tipo)
      ? ((await response.json().catch(() => null)) as { message?: string } | null)
      : null
    throw new ApiError(response.status, corpo?.message ?? 'O servidor não devolveu um PDF válido.')
  }

  return response.blob()
}

async function enviar<T>(url: string, metodo: 'POST' | 'PUT', body: unknown): Promise<T> {
  const response = await fetch(`${BASE}${url}`, {
    method: metodo,
    headers: cabecalhos({ 'Content-Type': 'application/json' }),
    credentials: 'same-origin',
    body: JSON.stringify(body),
  })
  if (!response.ok) {
    const erro = (await response.json().catch(() => null)) as { message?: string } | null
    // Mantém o status para a UI distinguir, por exemplo, 403 do tutor (upgrade) de falha de rede.
    throw new ApiError(response.status, erro?.message ?? 'Erro ao enviar a resposta')
  }
  return response.json() as Promise<T>
}

async function remover<T>(url: string): Promise<T> {
  const response = await fetch(`${BASE}${url}`, {
    method: 'DELETE',
    headers: cabecalhos(),
    credentials: 'same-origin',
  })
  if (!response.ok) {
    const erro = (await response.json().catch(() => null)) as { message?: string } | null
    throw new ApiError(response.status, erro?.message ?? 'Erro ao excluir')
  }
  return response.json() as Promise<T>
}

function post<T>(url: string, body: unknown): Promise<T> {
  return enviar<T>(url, 'POST', body)
}

function put<T>(url: string, body: unknown): Promise<T> {
  return enviar<T>(url, 'PUT', body)
}

function qs(params: Record<string, string | number | undefined>): string {
  const search = new URLSearchParams()
  Object.entries(params).forEach(([chave, valor]) => {
    if (valor !== undefined && valor !== '' && valor !== 'TODOS' && valor !== 'TODAS') {
      search.set(chave, String(valor))
    }
  })
  const texto = search.toString()
  return texto ? `?${texto}` : ''
}

export interface Question {
  id: number
  materia: string
  assunto: string
  origem: 'PROVA' | 'AUTORAL'
  banca: string | null
  ano: number | null
  orgao: string | null
  cargo: string | null
  dificuldade: number
  enunciado: string
  alternativas: string[]
  concursos: string[]
  precedente: string | null
  verificadoEm: string | null
}

export interface Answer {
  acertou: boolean
  correta: number
  gabarito: string
  explicacao: string | null
  fundamento: string | null
  assunto: string
  origem: 'PROVA' | 'AUTORAL'
  precedente: string | null
  verificadoEm: string | null
  /** Questões que ainda restam hoje no plano gratuito; null/ausente = ilimitado. */
  restantesHoje?: number | null
}

export interface Topico {
  materia: string
  assunto: string
  total: number
}

export interface Banca {
  banca: string
  questoes: number
}

export interface Concurso {
  id: string
  total: number
}

/** Categorias editoriais do material de estudo (a API pode evoluir sem quebrar a UI). */
export type CategoriaMaterial = 'LEI' | 'REGIMENTO' | 'RESOLUCAO' | 'EDITAL' | 'OUTRO'

export interface MaterialResumo {
  slug: string
  titulo: string
  resumo: string
  categoria: CategoriaMaterial | string
  fonte: string
  ordem: number
  /** Opcionais: quando o material estiver ancorado em um tópico, o CTA já filtra. */
  materia?: string | null
  assunto?: string | null
}

export interface Material extends MaterialResumo {
  /** Certame dono do material. */
  concurso?: string
  /** Texto puro, com parágrafos separados por linha em branco. Nunca HTML. */
  conteudo: string
}

export interface MapaMentalRamo {
  titulo: string
  itens: string[]
}

/** Resumo visual do material: tema central e ramos, sempre texto puro. */
export interface MapaMental {
  titulo: string
  tema: string
  ramos: MapaMentalRamo[]
}

export interface MateriaStats {
  materia: string
  respondidas: number
  acertos: number
}

export interface Desempenho {
  respondidas: number
  acertos: number
  percentual: number
  porMateria: MateriaStats[]
}

export interface Usuario {
  id: number
  nome: string
  email: string
  admin: boolean
  emailVerificado: boolean
  temSenha: boolean
}

export interface Auth {
  token: string | null
  usuario: Usuario
}

export interface EvolucaoPonto {
  dia: string
  respondidas: number
  acertos: number
  percentual: number
}

export interface Evolucao {
  respondidas: number
  acertos: number
  percentual: number
  tempoEstudoSegundos: number
  serie: EvolucaoPonto[]
}


export interface Plano {
  /** Ausente no contrato novo de `/planos`; mantido opcional para compatibilidade. */
  id?: number
  codigo: string
  nome: string
  valorCentavos: number
  ciclo: string | null
  /** FREE: limite diário; -1 = ilimitado nos planos pagos. */
  limiteDiarioQuestoes: number
  /** Campos do contrato de escopo por certame (backend pode ainda não expor). */
  certamesMaximos?: number
  tutorIa?: boolean
  /** -1 = ilimitado. */
  cotaTutorDiaria?: number
  ilimitado?: boolean
  pago?: boolean
}

export interface TutorUso {
  usado: number
  /** -1 = ilimitado. */
  cota: number
}

export interface AssinaturaAtual {
  status: string
  plano: Plano
  periodoFim: string | null
  /** Campos legados — o contrato novo não os exige. */
  cancelaNoFim?: boolean
  carenciaFim?: string | null
  liberaPro?: boolean
  pagamentoConfigurado?: boolean
  /** Certames contratados; vazio/ausente = sem escopo (FREE). */
  certames?: string[]
  /** Quando ausente, a UI deriva do plano para não bloquear um Plus legado. */
  tutorIa?: boolean
  tutorUso?: TutorUso
  podeTrocarCertame?: boolean
}

export interface UsoPlano {
  plano: Plano
  limiteDiarioQuestoes: number
  ilimitado: boolean
  respondidasHoje: number
}

export interface AdminUsuario {
  id: number
  nome: string
  email: string
  admin: boolean
  criadaEm: string
  plano: string
  statusAssinatura: string
  periodoFim: string | null
  liberaPro: boolean
  certames: string[]
}

export interface AdminAssinatura {
  plano: string
  status: string
  periodoFim: string | null
  liberaPro: boolean
}

/** Dados do comprador exigidos pelo Asaas (cartão e Pix). */
export interface CheckoutCliente {
  nome?: string
  cpfCnpj?: string
  telefone?: string
  cep?: string
  endereco?: string
  numero?: string
  bairro?: string
}

export interface MateriaResumo {
  materia: string
  questoes: number
}

/** Números reais do banco para a landing (GET /api/publico/resumo). */
export interface ResumoBanco {
  questoes: number
  provasOficiais: number
  comentadas: number
  assuntos: number
  certames: number
}

/** Certame pronto (com material ou banco próprio), para a landing. */
export interface CertamePublico {
  id: string
  questoes: number
  materiais: number
  banca: string | null
}

export interface QuestaoPublica {
  id: number
  materia: string
  assunto: string
  enunciado: string
  alternativas: string[]
  origem: 'PROVA' | 'AUTORAL'
  banca: string
  ano: number
}

export interface RespostaPublica {
  acertou: boolean
  gabarito: number
  explicacao: string | null
  fundamento: string | null
}

/** Comentário de aluno em uma questão (autor já abreviado pelo servidor). */
export interface ComentarioQuestao {
  id: number
  /** Id do comentário principal, quando este é uma resposta. */
  respostaDe: number | null
  autor: string
  texto: string
  criadoEm: string
  meu: boolean
  podeApagar: boolean
  curtidas: number
  curtiu: boolean
  denunciado: boolean
  /** O autor apagou: fica só o marcador, para preservar as respostas. */
  removido: boolean
}

/** Números de operação do painel admin. */
export interface ResumoAdmin {
  alunos: number
  novos7: number
  novos30: number
  assinaturasPagas: number
  emAtraso: number
  canceladas: number
  novasAssinaturas30: number
  /** Estimativa: soma dos planos das assinaturas pagas ativas e em atraso (plano anual ÷ 12). */
  receitaMensalCentavos: number
  porPlano: { plano: string; ativas: number }[]
  reportesAbertos: number
  denunciasAbertas: number
  questoesAtivas: number
  questoesInativas: number
}

export interface QuestaoAdmin {
  id: number
  materia: string | null
  assunto: string | null
  banca: string | null
  ano: number | null
  origem: string | null
  enunciado: string
  ativa: boolean
}

export type StatusDenuncia = 'ABERTA' | 'RESOLVIDA' | 'DESCARTADA'

/** Denúncia de comentário, como o admin vê na fila (texto nulo se o comentário já saiu do ar). */
export interface DenunciaComentarioAdmin {
  id: number
  comentarioId: number
  questaoId: number | null
  autor: string | null
  texto: string | null
  motivo: string | null
  status: StatusDenuncia
  criadaEm: string
  resolvidaEm: string | null
}

export type MotivoReporte = 'GABARITO' | 'ENUNCIADO' | 'ALTERNATIVAS' | 'COMENTARIO' | 'DESATUALIZADA' | 'OUTRO'
export type StatusReporte = 'ABERTO' | 'RESOLVIDO' | 'DESCARTADO'

/** Reporte de erro em questão, como o admin vê na fila. */
export interface ReporteAdmin {
  id: number
  questaoId: number
  materia: string | null
  assunto: string | null
  banca: string | null
  enunciado: string | null
  alternativas: string[]
  correta: number
  motivo: MotivoReporte
  descricao: string | null
  status: StatusReporte
  resposta: string | null
  criadoEm: string
  resolvidoEm: string | null
  autorAnonimizado: boolean
}

/** Central de ajuda: se o formulário envia e para qual e-mail apontar o mailto. */
export interface SuporteInfo {
  envioDisponivel: boolean
  email: string | null
}

export interface ContatoSuporte {
  nome?: string
  email: string
  assunto: string
  mensagem: string
  /** Honeypot: campo invisível; gente de verdade deixa vazio. */
  site?: string
}

/** Funil de conversão (GET /api/admin/funil). */
export interface FunilResumo {
  dias: number
  etapas: { chave: string; rotulo: string; total: number }[]
  /** Visitantes distintos de cada origem em cada etapa do navegador (ver `EventoFunil`). */
  origens: { origem: string; etapas: Record<EventoFunil, number> }[]
}

export const api = {
  // ---------------------------------------------------------------- pratica gratis
  publicoMaterias: () => get<MateriaResumo[]>('/publico/materias'),
  publicoResumo: () => get<ResumoBanco>('/publico/resumo'),
  publicoCertames: () => get<CertamePublico[]>('/publico/certames'),
  publicoQuestoes: (materia: string, quantidade = 10) =>
    get<QuestaoPublica[]>('/publico/questoes' + qs({ materia, quantidade })),
  publicoResponder: (questaoId: number, alternativa: number) =>
    post<RespostaPublica>('/publico/responder', { questaoId, alternativa }),

  // ---------------------------------------------------------------- central de ajuda
  suporteInfo: () => get<SuporteInfo>('/publico/suporte'),
  suporteContato: (dados: ContatoSuporte) => post<{ ok: boolean }>('/publico/suporte/contato', dados),

  // ---------------------------------------------------------------- planos
  planos: () => get<Plano[]>('/planos'),
  assinatura: () => get<AssinaturaAtual>('/assinatura'),
  usoPlano: () => get<UsoPlano>('/assinatura/uso'),
  /** Checkout do plano com os certames escolhidos (Básico 1, Plus até 3). */
  iniciarCheckout: (
    plano: string,
    certames: string[],
    metodo: 'CARTAO' | 'PIX' = 'CARTAO',
    cliente?: CheckoutCliente,
  ) =>
    post<{ url: string }>('/assinatura/checkout', { plano, certames, metodo, ...cliente }),
  /** Troca os certames da assinatura; o backend limita a 1 troca por ciclo. */
  trocarCertames: (certames: string[]) =>
    put<{ ok: boolean }>('/assinatura/certames', { certames }),

  adminFunil: (dias: number) => get<FunilResumo>(`/admin/funil?dias=${dias}`),
  adminUsuarios: (busca?: string) =>
    get<AdminUsuario[]>(`/admin/usuarios${busca ? `?q=${encodeURIComponent(busca)}` : ''}`),
  adminConceder: (email: string, plano: string, dias: number) =>
    post<AdminAssinatura>('/admin/assinaturas/conceder', { email, plano, dias }),
  adminRevogar: (email: string) =>
    post<AdminAssinatura>('/admin/assinaturas/revogar', { email }),
  /** Exceção manual: define os certames da assinatura ativa de um aluno (sem limite do plano). */
  adminDefinirCertames: (id: number, certames: string[]) =>
    put<string[]>(`/admin/usuarios/${id}/certames`, { certames }),
  cancelarAssinatura: () => post<{ ok: boolean }>('/assinatura/cancelar', {}),

  cadastro: (nome: string, email: string, senha: string,
             aceitouTermos: boolean, aceitouPrivacidade: boolean) =>
    post<Auth>('/cadastro', { nome, email, senha, aceitouTermos, aceitouPrivacidade }),
  entrarComGoogle: (credential: string) => post<Auth>('/google', { credential }),
  login: (email: string, senha: string) =>
    post<Auth>('/login', { email, senha }),
  verificarEmail: (token: string) =>
    post<{ ok: boolean }>('/verificar-email', { token }),
  reenviarVerificacao: (email: string) =>
    post<{ ok: boolean }>('/reenviar-verificacao', { email }),
  solicitarReset: (email: string) =>
    post<{ ok: boolean }>('/solicitar-reset', { email }),
  resetarSenha: (token: string, novaSenha: string) =>
    post<{ ok: boolean }>('/resetar-senha', { token, novaSenha }),
  // conta com senha: manda senha; conta so'-Google: manda credential (ID token)
  alterarEmail: (senha: string | null, novoEmail: string, credential?: string) =>
    post<{ ok: boolean }>('/usuario/alterar-email', { senha, novoEmail, credential }),
  definirSenha: (senhaAtual: string | null, novaSenha: string, credential?: string) =>
    post<Auth>('/usuario/senha', { senhaAtual, novaSenha, credential }),
  confirmarAlteracaoEmail: (token: string) =>
    post<{ ok: boolean }>('/usuario/confirmar-email', { token }),
  dadosPessoais: () => get<Record<string, unknown>>('/usuario/dados'),
  /** Direito ao esquecimento (LGPD): apaga a conta e todos os dados (simples, sem senha). */
  excluirConta: () => remover<{ ok: boolean }>('/conta'),
  logout: () => post<{ ok: boolean }>('/logout', {}),
  usuario: () => get<Usuario>('/usuario'),

  bancas: () => get<Banca[]>('/bancas'),
  /** Sem argumento = escopado ao plano (filtros). `catalogo` = lista completa para o checkout. */
  concursos: (catalogo = false) =>
    get<Concurso[]>(`/concursos${catalogo ? '?catalogo=true' : ''}`),
  topicos: (banca?: string, concurso?: string) =>
    get<Topico[]>(`/topicos${qs({ banca, concurso })}`),
  questoes: (banca?: string, concurso?: string, materia?: string, assunto?: string, quantidade = 10) =>
    get<Question[]>(`/questoes${qs({ banca, concurso, materia, assunto, quantidade })}`),
  questoesPdf: (
    banca?: string,
    concurso?: string,
    materia?: string,
    assunto?: string,
    quantidade = 10,
    gabarito = false,
  ) =>
    getBlob(
      `/questoes/pdf${qs({ banca, concurso, materia, assunto, quantidade, gabarito: gabarito ? 'true' : undefined })}`,
      'Não foi possível gerar o PDF das questões.',
    ),
  comentarios: (id: number) => get<ComentarioQuestao[]>(`/questoes/${id}/comentarios`),
  comentar: (id: number, texto: string, respostaDe?: number) =>
    post<ComentarioQuestao>(`/questoes/${id}/comentarios`, { texto, respostaDe: respostaDe ?? null }),
  curtirComentario: (id: number) =>
    post<{ curtidas: number; curtiu: boolean }>(`/comentarios/${id}/curtir`, {}),
  denunciarComentario: (id: number, motivo: string) =>
    post<{ ok: boolean }>(`/comentarios/${id}/denunciar`, { motivo }),
  adminResumo: () => get<ResumoAdmin>('/admin/resumo'),
  adminQuestoes: (q: string, situacao: 'TODAS' | 'ATIVAS' | 'INATIVAS') =>
    get<QuestaoAdmin[]>(`/admin/questoes?q=${encodeURIComponent(q)}&situacao=${situacao}`),
  adminDefinirQuestaoAtiva: (id: number, ativa: boolean) =>
    post<QuestaoAdmin>(`/admin/questoes/${id}/ativa`, { ativa }),
  adminDenuncias: (status: StatusDenuncia | 'TODOS' = 'ABERTA') =>
    get<DenunciaComentarioAdmin[]>(`/admin/comentarios/denuncias?status=${status}`),
  adminTratarDenuncia: (id: number, acao: 'REMOVER' | 'DESCARTAR') =>
    post<{ ok: boolean }>(`/admin/comentarios/denuncias/${id}`, { acao }),
  apagarComentario: (id: number) => remover<{ ok: boolean }>(`/comentarios/${id}`),
  reportarQuestao: (id: number, motivo: MotivoReporte, descricao: string) =>
    post<{ ok: boolean }>(`/questoes/${id}/reportar`, { motivo, descricao }),
  adminReportes: (status: StatusReporte | 'TODOS' = 'ABERTO') =>
    get<ReporteAdmin[]>(`/admin/reportes?status=${status}`),
  adminTratarReporte: (id: number, status: StatusReporte, resposta: string) =>
    post<{ ok: boolean }>(`/admin/reportes/${id}`, { status, resposta }),
  responder: (id: number, alternativa: number) =>
    post<Answer>(`/questoes/${id}/responder`, { alternativa }),
  desempenho: (banca?: string, concurso?: string) =>
    get<Desempenho>(`/desempenho${qs({ banca, concurso })}`),
  evolucao: (banca?: string, concurso?: string, materia?: string, dias = 30) =>
    get<Evolucao>(`/evolucao${qs({ banca, concurso, materia, dias })}`),
  registrarEstudo: (materia: string | null, duracaoSegundos: number) =>
    post<{ ok: boolean }>('/estudo', { materia, duracaoSegundos }),

  // material de estudo (somente leitura, texto puro)
  materiais: (concurso: string) =>
    get<MaterialResumo[]>(`/materiais${qs({ concurso })}`),
  material: (slug: string) =>
    get<Material>(`/materiais/${encodeURIComponent(slug)}`),
  mapaMental: (slug: string) =>
    get<MapaMental>(`/materiais/${encodeURIComponent(slug)}/mapa-mental`),
  materialPdf: (slug: string) =>
    getBlob(
      `/materiais/${encodeURIComponent(slug)}/pdf`,
      'Não foi possível gerar o PDF deste material.',
    ),

  // tutor (chat)
  configDeepseek: () => get<ConfigStatus>('/config/deepseek'),
  salvarChave: (apiKey: string) => post<ConfigStatus>('/config/deepseek', { apiKey }),
  chat: (mensagens: ChatMensagem[], contexto: ContextoQuestao | null) =>
    post<{ resposta: string }>('/chat', { mensagens, contexto }),

  // simulado
  simulado: (banca?: string, concurso?: string, quantidade = 60) =>
    get<Simulado>(`/simulado${qs({ banca, concurso, quantidade })}`),
  corrigirSimulado: (concurso: string, respostas: RespostaSimulado[]) =>
    post<Correcao>('/simulado/corrigir', { concurso, respostas }),

  // planejamento de estudos: editais, plano, cronograma, revisões e estatísticas
  editais: (filtro: FiltroEditais = {}) => get<EditalResumo[]>(`/publico/editais${qs({ ...filtro })}`),
  editalPublico: (certame: string) =>
    get<EditalDetalhe>(`/publico/editais/${encodeURIComponent(certame)}`),
  edital: (certame: string) => get<EditalDetalhe>(`/editais/${encodeURIComponent(certame)}`),
  marcarTopico: (certame: string, chave: string, status: StatusTopico) =>
    post<ProgressoTopico>(`/editais/${encodeURIComponent(certame)}/progresso`, { chave, status }),
  planoEstudo: () => get<{ plano: PlanoEstudo | null }>('/plano-estudo'),
  salvarPlanoEstudo: (plano: PlanoEstudoRequest) => enviar<PlanoEstudo>('/plano-estudo', 'PUT', plano),
  excluirPlanoEstudo: () => remover<{ ok: boolean }>('/plano-estudo'),
  hoje: () => get<HojeEstudo>('/plano-estudo/hoje'),
  cronograma: (dias = 14) => get<Cronograma>(`/plano-estudo/cronograma${qs({ dias })}`),
  concluirTopico: (chave: string) => post<ProgressoTopico>('/plano-estudo/topicos/concluir', { chave }),
  concluirRevisao: (id: number) => post<{ ok: boolean }>(`/revisoes/${id}/concluir`, {}),
  registrarSessao: (sessao: SessaoEstudoRequest) => post<{ ok: boolean }>('/plano-estudo/sessoes', sessao),
  estatisticasEstudo: (certame?: string) =>
    get<EstatisticasEstudo>(`/plano-estudo/estatisticas${qs({ certame })}`),
  // modo de revisão: acertei / errei / dúvida
  revisaoQuestoes: (filtro: FiltroRevisao, pagina = 0, tamanho = 20) =>
    get<PaginaRevisao>(`/revisao-questoes${qs({ ...filtro, pagina, tamanho })}`),
  revisaoQuestao: (id: number) => get<DetalheRevisao>(`/revisao-questoes/${id}`),
  marcarDuvida: (id: number, duvida: boolean) =>
    enviar<{ duvida: boolean }>(`/questoes/${id}/duvida`, 'PUT', { duvida }),
  duvidasDasQuestoes: (ids: number[]) => post<{ ids: number[] }>('/questoes/duvidas', { ids }),
  refazerQuestoes: (filtro: FiltroRevisao, quantidade: number) =>
    post<Question[]>('/revisao-questoes/refazer', { ...filtro, quantidade, embaralhar: true }),

  // jurisprudência dos tribunais superiores (súmulas, teses e orientações)
  jurisprudencias: (filtro: FiltroJurisprudencia = {}) =>
    get<PaginaJurisprudencias>(`/jurisprudencias${qs({ ...filtro })}`),
  vitrineJurisprudencia: (quantidade = 18) =>
    get<Jurisprudencia[]>(`/jurisprudencias/vitrine${qs({ quantidade })}`),
  filtrosJurisprudencia: () => get<FiltrosJurisprudencia>('/jurisprudencias/filtros'),

  // treino de discursiva
  discursivaAcesso: () => get<DiscursivaAcesso>('/discursiva/acesso'),
  discursivaCertames: () => get<DiscursivaCertame[]>('/discursiva/certames'),
  discursivaTemas: (certame: string) =>
    get<DiscursivaTemaResumo[]>(`/discursiva/temas${qs({ certame })}`),
  discursivaTema: (id: number) => get<DiscursivaTema>(`/discursiva/temas/${id}`),
  discursivaSalvarRascunho: (temaId: number, texto: string, tempoSegundos: number) =>
    put<DiscursivaResposta>(`/discursiva/temas/${temaId}/rascunho`, { texto, tempoSegundos }),
  discursivaEnviar: (temaId: number, texto: string, tempoSegundos: number) =>
    post<DiscursivaResposta>(`/discursiva/temas/${temaId}/respostas`, { texto, tempoSegundos }),
  discursivaHistorico: (temaId?: number) =>
    get<DiscursivaRespostaResumo[]>(`/discursiva/respostas${qs({ temaId })}`),
  discursivaResposta: (id: number) => get<DiscursivaResposta>(`/discursiva/respostas/${id}`),
  discursivaAutoavaliar: (id: number, notas: { criterioId: number; nota: number }[]) =>
    put<DiscursivaResposta>(`/discursiva/respostas/${id}/autoavaliacao`, { notas }),
  discursivaCorrecaoIa: (id: number) =>
    post<DiscursivaResposta>(`/discursiva/respostas/${id}/correcao-ia`, {}),
  discursivaExcluir: async (id: number) => {
    const response = await fetch(`${BASE}/discursiva/respostas/${id}`, {
      method: 'DELETE',
      headers: cabecalhos(),
      credentials: 'same-origin',
    })
    if (!response.ok) {
      const erro = (await response.json().catch(() => null)) as { message?: string } | null
      throw new ApiError(response.status, erro?.message ?? 'Erro ao excluir')
    }
  },

  adminAtualizarEdital: (certame: string, dados: EditalAdminDados) =>
    enviar<EditalResumo>(`/admin/editais/${encodeURIComponent(certame)}`, 'PUT', dados),
}

// ---------------------------------------------------------------- planejamento

export type AreaEdital =
  | 'POLICIAL' | 'FISCAL' | 'SAUDE' | 'EDUCACAO' | 'TRIBUNAIS' | 'LEGISLATIVO' | 'PREVIDENCIA'
  | 'CONSELHOS' | 'ADMINISTRATIVA'
export type SituacaoEdital = 'ABERTO' | 'PREVISTO' | 'AUTORIZADO' | 'ENCERRADO' | 'A_CONFIRMAR'
export type EscolaridadeEdital = 'MEDIO' | 'SUPERIOR' | 'MEDIO_SUPERIOR'
export type StatusTopico = 'NAO_INICIADO' | 'ESTUDANDO' | 'ESTUDADO'
export type TipoTarefa = 'TEORIA' | 'QUESTOES' | 'REVISAO'

export interface FiltroEditais {
  area?: string
  uf?: string
  escolaridade?: string
  situacao?: string
  busca?: string
}

export interface EditalResumo {
  certame: string
  titulo: string
  orgao: string
  cargo: string
  banca: string | null
  area: AreaEdital
  escolaridade: EscolaridadeEdital
  uf: string | null
  situacao: SituacaoEdital
  inscricoesInicio: string | null
  inscricoesFim: string | null
  dataProva: string | null
  vagas: number | null
  remuneracao: string | null
  linkOficial: string | null
  materias: number
  topicos: number
  diasParaFimInscricao: number | null
}

export interface MaterialLink {
  slug: string
  titulo: string
}

export interface TopicoEdital {
  chave: string
  paiChave: string | null
  nome: string
  assunto: string | null
  ordem: number
  questoes: number
  status: StatusTopico
  estudadoEm: string | null
  respondidas: number | null
  acertos: number | null
  materiais: MaterialLink[]
  proximaRevisao: string | null
}

export interface MateriaEdital {
  materia: string
  peso: number
  totalTopicos: number
  estudados: number
  percentual: number
  topicos: TopicoEdital[]
  materiais: MaterialLink[]
}

export interface EditalDetalhe {
  edital: EditalResumo
  totalTopicos: number
  estudados: number
  percentual: number
  materias: MateriaEdital[]
  planoAtivo: boolean
}

export interface ProgressoTopico {
  chave: string
  status: StatusTopico
  estudadoEm: string | null
  revisoesAgendadas: number
}

export interface PlanoEstudoRequest {
  certame: string
  modo: 'SEMANAL' | 'CICLO'
  minutosSemana: number[]
  blocoMinutos: number
  dificuldades: Record<string, number>
  lembreteEmail: boolean
}

export interface PlanoEstudo {
  certame: string
  tituloEdital: string
  modo: 'SEMANAL' | 'CICLO'
  minutosSemana: number[]
  blocoMinutos: number
  dificuldades: Record<string, number>
  lembreteEmail: boolean
  minutosSemanais: number
  ciclo: string[]
  cicloPosicao: number
}

export interface TarefaEstudo {
  id: string
  tipo: TipoTarefa
  materia: string | null
  chave: string | null
  assunto: string | null
  titulo: string
  minutos: number
  questoes: number
  revisaoId: number | null
  concluida: boolean
}

export interface DiaCronograma {
  data: string
  minutosDisponiveis: number
  minutosPlanejados: number
  tarefas: TarefaEstudo[]
}

export interface Cronograma {
  plano: PlanoEstudo
  dias: DiaCronograma[]
  topicosPendentes: number
  previsaoConclusao: string | null
}

export interface HojeEstudo {
  plano: PlanoEstudo
  data: string
  minutosDisponiveis: number
  minutosFeitos: number
  tarefas: TarefaEstudo[]
  revisoesAtrasadas: number
  proximosDias: DiaCronograma[]
}

export interface SessaoEstudoRequest {
  materia: string | null
  duracaoSegundos: number
  tipo: TipoTarefa | null
  chave: string | null
}

export interface AvancoMateria {
  materia: string
  topicos: number
  estudados: number
  percentual: number
  respondidas: number
  acertos: number
  aproveitamento: number | null
}

export interface TopicoDesempenho {
  materia: string
  nome: string
  respondidas: number
  acertos: number
  aproveitamento: number
}

export interface EstatisticasEstudo {
  certame: string
  totalTopicos: number
  estudados: number
  percentual: number
  materias: AvancoMateria[]
  fortes: TopicoDesempenho[]
  fracos: TopicoDesempenho[]
  sequenciaDias: number
  melhorSequencia: number
  minutosTotais: number
  minutosSemana: number
  metaSemanalMinutos: number
  minutosPorTipo: Record<string, number>
  ultimos28Dias: { data: string; minutos: number; questoes: number }[]
  revisoesFeitas: number
  revisoesPendentes: number
}

export interface EditalAdminDados {
  situacao: SituacaoEdital
  inscricoesInicio: string | null
  inscricoesFim: string | null
  dataProva: string | null
  vagas: number | null
  remuneracao: string | null
  linkOficial: string | null
}

export interface Simulado {
  concurso: string
  nome: string
  totalPrevisto: number
  totalGerado: number
  questoes: Question[]
  avisos: string[]
}

export interface RespostaSimulado {
  questaoId: number
  alternativa: number
}

export interface CorrecaoItem {
  questaoId: number
  materia: string
  assunto: string
  origem: string
  correta: number
  gabarito: string
  alternativaAluno: number | null
  acertou: boolean
  explicacao: string | null
  fundamento: string | null
}

export interface MateriaResultado {
  materia: string
  acertos: number
  total: number
}

export interface Correcao {
  acertos: number
  total: number
  percentual: number
  porMateria: MateriaResultado[]
  itens: CorrecaoItem[]
}

export interface ChatMensagem {
  role: 'user' | 'assistant'
  content: string
}

export interface ContextoQuestao {
  materia: string
  assunto: string
  enunciado: string
  alternativas: string[]
  gabarito: string | null
  alternativaAluno: string | null
  acertou: boolean | null
  fundamento: string | null
  explicacao: string | null
}

export interface ConfigStatus {
  configurado: boolean
  modelo: string
}

// ---------------------------------------------------------------- modo de revisão

export type StatusRevisao = 'TODAS' | 'ACERTEI' | 'ERREI' | 'DUVIDA' | 'ERREI_ALGUMA_VEZ'

export interface FiltroRevisao {
  status?: StatusRevisao
  concurso?: string
  materia?: string
}

export interface ItemRevisao {
  questaoId: number
  materia: string
  assunto: string
  banca: string | null
  ano: number | null
  orgao: string | null
  enunciado: string
  tentativas: number
  acertos: number
  ultimaAcertou: boolean | null
  ultimaEm: string | null
  duvida: boolean
  ativa: boolean
  noEscopo: boolean
}

export interface PaginaRevisao {
  itens: ItemRevisao[]
  total: number
  pagina: number
  tamanho: number
  contagens: { todas: number; acertei: number; errei: number; duvida: number; erreiAlgumaVez: number }
  materias: string[]
}

export interface DetalheRevisao {
  questao: Question
  correta: number
  gabarito: string
  explicacao: string | null
  fundamento: string | null
  duvida: boolean
  tentativas: { escolhida: number; letra: string; acertou: boolean; em: string }[]
}

// ---------------------------------------------------------------- jurisprudência

/**
 * Tipos conhecidos: `sumula_vinculante`, `sumula`, `tese_repercussao_geral`,
 * `tese_repetitivo`, `orientacao_jurisprudencial` e `tese_irr`. Fica `string`
 * para um tipo novo do backend não quebrar a tela (a UI mostra o valor cru).
 */
export interface Jurisprudencia {
  id: number
  tribunal: string
  tipo: string
  /** Número do enunciado/tema como vem da fonte (ex.: "14", "1234", "SDI-1-123"). */
  numeroTema: string | null
  materia: string | null
  enunciado: string
  /** Valores variados da fonte (vigente, cancelada, "Há; Trânsito em Julgado"…). */
  situacao: string | null
  dataAprovacaoPublicacao: string | null
  fonteUrl: string | null
  observacoes: string | null
  /** Ano de aprovação/publicação; nulo quando a fonte não traz a data. */
  ano: number | null
}

export interface PaginaJurisprudencias {
  itens: Jurisprudencia[]
  total: number
  pagina: number
  tamanho: number
  totalPaginas: number
}

export interface OpcaoFiltro {
  valor: string
  total: number
}

export interface FiltrosJurisprudencia {
  total: number
  tribunais: OpcaoFiltro[]
  tipos: OpcaoFiltro[]
  materias: OpcaoFiltro[]
  situacoes: OpcaoFiltro[]
  anos: OpcaoFiltro[]
}

export interface FiltroJurisprudencia {
  tribunal?: string
  tipo?: string
  materia?: string
  situacao?: string
  ano?: number
  q?: string
  pagina?: number
  tamanho?: number
}

/* ---- treino de discursiva ---- */

export interface DiscursivaAcesso {
  plano: string
  limiteSemanal: number | null
  enviadasSemana: number
  restantesSemana: number | null
  correcaoIa: boolean
  caracteresPorLinha: number
  maxCaracteres: number
}

export interface DiscursivaCertame {
  certame: string
  temas: number
  redacoes: number
  situacoes: number
  liberado: boolean
}

export interface DiscursivaTemaResumo {
  id: number
  codigo: string
  certame: string
  tipo: 'REDACAO' | 'SITUACAO_PROBLEMA' | string
  formacao: string | null
  materia: string
  assunto: string
  titulo: string
  limiteLinhas: number
  linhasMinimas: number | null
  pontuacaoMaxima: number
  tentativas: number
  melhorNota: number | null
  temRascunho: boolean
}

export interface DiscursivaTema {
  tema: DiscursivaTemaResumo
  enunciado: string
  rascunho: DiscursivaResposta | null
}

export interface DiscursivaCriterio {
  id: number
  ordem: number
  nome: string
  descricao: string
  pontosMax: number
}

export interface DiscursivaEspelho {
  criterios: DiscursivaCriterio[]
  respostaModelo: string
  errosComuns: string[]
  fundamento: string | null
}

export interface DiscursivaRespostaResumo {
  id: number
  temaId: number
  temaTitulo: string
  certame: string
  tipo: string
  status: 'RASCUNHO' | 'ENVIADA' | string
  linhas: number
  caracteres: number
  palavras: number
  tempoSegundos: number | null
  criadaEm: string
  enviadaEm: string | null
  notaTotal: number | null
  pontuacaoMaxima: number
}

export interface DiscursivaResposta {
  resumo: DiscursivaRespostaResumo
  texto: string
  limiteLinhas: number
  linhasMinimas: number | null
  notas: { criterioId: number; nota: number }[]
  correcaoIa: string | null
  correcaoIaEm: string | null
  espelho: DiscursivaEspelho | null
}
