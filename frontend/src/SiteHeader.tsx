import { useEffect, useState } from 'react'
import { ArrowRight, Mail, Menu, UserRound } from 'lucide-react'
import Logo from './Logo'
import Sheet from './Sheet'
import { registrarEvento } from './funil'

export type PaginaPublica = 'inicio' | 'pratica' | 'planos'

const ITENS: { id: PaginaPublica; rotulo: string }[] = [
  { id: 'inicio', rotulo: 'Início' },
  { id: 'pratica', rotulo: 'Praticar grátis' },
  { id: 'planos', rotulo: 'Planos' },
]

/** Cabeçalho do site aberto (visitante ainda não autenticado). */
export default function SiteHeader({
  atual,
  onNavegar,
  onEntrar,
  onCriarConta,
}: {
  atual: PaginaPublica
  onNavegar: (pagina: PaginaPublica) => void
  onEntrar: () => void
  onCriarConta: () => void
}) {
  // o cabeçalho público só aparece para visitante: é a "visita" do funil (1 por sessão)
  useEffect(() => registrarEvento('visita'), [])
  const [menuAberto, setMenuAberto] = useState(false)

  function irPara(pagina: PaginaPublica) {
    setMenuAberto(false)
    onNavegar(pagina)
  }

  return (
    <header className="sticky top-0 z-30 border-b border-ink-200/90 bg-surface/95 backdrop-blur supports-[backdrop-filter]:bg-surface/80">
      <div className="mx-auto flex w-full max-w-6xl items-center gap-2 px-4 py-2.5 sm:px-6">
        <button
          type="button"
          onClick={() => irPara('inicio')}
          className="flex min-h-11 min-w-0 items-center gap-2.5 rounded-xl pr-1 text-left"
          aria-label="QB Concurso — início"
        >
          <Logo className="h-9 w-9 shrink-0 sm:h-10 sm:w-10" />
          <span className="min-w-0">
            <span className="block truncate text-[15px] font-bold leading-tight tracking-tight text-ink-900 sm:text-[17px]">
              QB Concurso
            </span>
            <span className="hidden truncate text-[11px] font-medium text-ink-500 lg:block">
              Quebrando a Banca
            </span>
          </span>
        </button>

        <nav aria-label="Seções do site" className="ml-auto hidden items-center gap-1 md:flex">
          {ITENS.map((item) => (
            <button
              key={item.id}
              type="button"
              onClick={() => onNavegar(item.id)}
              aria-current={atual === item.id ? 'page' : undefined}
              className={
                atual === item.id
                  ? 'min-h-11 whitespace-nowrap rounded-lg bg-brand-50 px-3 text-[13px] font-semibold text-brand-800'
                  : 'min-h-11 whitespace-nowrap rounded-lg px-3 text-[13px] font-semibold text-ink-600 transition hover:bg-ink-100 hover:text-ink-900'
              }
            >
              {item.rotulo}
            </button>
          ))}
        </nav>

        <div className="ml-auto flex items-center gap-1.5 md:ml-3">
          <button
            type="button"
            onClick={onEntrar}
            className="qb-btn-ghost min-h-11 px-3 text-[13px]"
          >
            Entrar
          </button>
          <button
            type="button"
            onClick={onCriarConta}
            className="qb-btn hidden whitespace-nowrap px-3.5 text-[13px] sm:inline-flex md:hidden lg:inline-flex"
          >
            Criar conta grátis
          </button>
          <button
            type="button"
            onClick={() => setMenuAberto((valor) => !valor)}
            aria-expanded={menuAberto}
            aria-controls="menu-publico"
            aria-haspopup="dialog"
            aria-label={menuAberto ? 'Fechar menu do site' : 'Abrir menu do site'}
            className="qb-icon-btn md:hidden"
          >
            <Menu className="h-5 w-5" aria-hidden="true" />
          </button>
        </div>
      </div>

      {/* navegação compacta no celular: mantém o estado ativo visível */}
      <nav
        aria-label="Seções do site"
        className="qb-tab-scroll flex gap-1 overflow-x-auto border-t border-ink-100 px-4 py-1.5 md:hidden"
      >
        {ITENS.map((item) => (
          <button
            key={item.id}
            type="button"
            onClick={() => onNavegar(item.id)}
            aria-current={atual === item.id ? 'page' : undefined}
            className={
              atual === item.id
                ? 'min-h-11 shrink-0 snap-start whitespace-nowrap rounded-lg bg-brand-50 px-3 text-[12px] font-semibold text-brand-800'
                : 'min-h-11 shrink-0 snap-start whitespace-nowrap rounded-lg px-3 text-[12px] font-semibold text-ink-600 transition hover:bg-ink-50 hover:text-ink-900'
            }
          >
            {item.rotulo}
          </button>
        ))}
      </nav>

      <Sheet
        open={menuAberto}
        onClose={() => setMenuAberto(false)}
        title="Navegar no site"
        description="Conheça a plataforma antes de criar sua conta."
        icon={<UserRound className="h-4 w-4" aria-hidden="true" />}
        side="bottom"
        overlayLabel="Fechar menu do site"
        panelId="menu-publico"
        footer={
          <div className="grid gap-2">
            <button
              type="button"
              onClick={() => {
                setMenuAberto(false)
                onCriarConta()
              }}
              className="qb-btn w-full"
            >
              Criar conta grátis
              <ArrowRight className="h-4 w-4" aria-hidden="true" />
            </button>
            <button
              type="button"
              onClick={() => {
                setMenuAberto(false)
                onEntrar()
              }}
              className="qb-btn-ghost w-full"
            >
              Já tenho conta — entrar
            </button>
          </div>
        }
      >
        <ul className="space-y-1 p-3">
          {ITENS.map((item) => {
            const ativo = atual === item.id
            return (
              <li key={item.id}>
                <button
                  type="button"
                  onClick={() => irPara(item.id)}
                  aria-current={ativo ? 'page' : undefined}
                  className={`flex min-h-[56px] w-full items-center justify-between rounded-xl px-3 text-left text-sm font-semibold transition-colors ${
                    ativo ? 'bg-brand-50 text-brand-900' : 'text-ink-700 hover:bg-ink-50'
                  }`}
                >
                  {item.rotulo}
                  {ativo ? <span className="qb-chip bg-brand-700 text-white">atual</span> : null}
                </button>
              </li>
            )
          })}
        </ul>
      </Sheet>
    </header>
  )
}

const CONTEUDO = [
  { href: '/editais', rotulo: 'Editais verticalizados' },
  { href: '/materiais', rotulo: 'Materiais de estudo' },
  { href: '/materias', rotulo: 'Questões por matéria' },
  { href: '/faq', rotulo: 'Perguntas frequentes' },
]

export function SiteFooter() {
  return (
    <footer className="border-t border-ink-200 bg-surface">
      <div className="mx-auto grid w-full max-w-6xl gap-6 px-4 py-8 text-[13px] text-ink-600 sm:px-6 sm:grid-cols-2 md:grid-cols-[1.4fr_1fr_1fr_1fr]">
        <div>
          <div className="flex items-center gap-2.5">
            <Logo className="h-8 w-8 shrink-0" />
            <span className="font-bold text-ink-900">QB Concurso</span>
          </div>
          <p className="mt-3 max-w-sm leading-relaxed">
            Questões comentadas, materiais e simulados por certame e banca.
          </p>
        </div>
        {/* links de verdade (não botões): é por aqui que o buscador chega às páginas de conteúdo */}
        <nav aria-label="Conteúdo aberto" className="flex flex-col">
          <span className="mb-1 font-semibold text-ink-900">Conteúdo aberto</span>
          {CONTEUDO.map((item) => (
            <a key={item.href} href={item.href} className="inline-flex min-h-11 items-center hover:text-brand-700">
              {item.rotulo}
            </a>
          ))}
        </nav>
        <nav aria-label="Institucional" className="flex flex-col">
          <span className="mb-1 font-semibold text-ink-900">Institucional</span>
          <a href="/sobre" className="inline-flex min-h-11 items-center hover:text-brand-700">
            Sobre
          </a>
          <a href="/contato" className="inline-flex min-h-11 items-center hover:text-brand-700">
            Contato
          </a>
          <a href="/termos.html" className="inline-flex min-h-11 items-center hover:text-brand-700">
            Termos de uso
          </a>
          <a href="/privacidade.html" className="inline-flex min-h-11 items-center hover:text-brand-700">
            Política de privacidade
          </a>
          <a
            href="mailto:contato@qbconcurso.com.br"
            className="inline-flex min-h-11 items-center gap-2 hover:text-brand-700"
          >
            <Mail className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
            contato@qbconcurso.com.br
          </a>
        </nav>
        <address className="not-italic leading-relaxed">
          <span className="mb-1 block font-semibold text-ink-900">QB Concurso</span>
          CNPJ 70.349.443/0001-78
          <br />
          Rua Raul de Azevedo, 180, Santo Antônio
          <br />
          Manaus/AM, CEP 69029-080
        </address>
      </div>
    </footer>
  )
}
