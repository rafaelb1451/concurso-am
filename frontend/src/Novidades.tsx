import { useEffect, useState } from 'react'
import Sheet from './Sheet'
import { Sparkles } from 'lucide-react'
import type { Usuario } from './api'
import { EVENTO_CONSENTIMENTO, lerConsentimento } from './consentimento'
import { CHAVE_NOVIDADES, NOVIDADES } from './novidades'

function jaVisto(): boolean {
  try {
    return localStorage.getItem(CHAVE_NOVIDADES) === NOVIDADES.id
  } catch {
    return false
  }
}

/** "O que mudou": aparece uma vez por versão, para quem está logado e já respondeu o aviso de cookies. */
export default function Novidades({ usuario }: { usuario: Usuario | null }) {
  const [visto, setVisto] = useState(jaVisto)
  const [cookiesRespondidos, setCookiesRespondidos] = useState(() => lerConsentimento() !== null)

  useEffect(() => {
    const atualizar = () => setCookiesRespondidos(lerConsentimento() !== null)
    window.addEventListener(EVENTO_CONSENTIMENTO, atualizar)
    return () => window.removeEventListener(EVENTO_CONSENTIMENTO, atualizar)
  }, [])

  function fechar() {
    try {
      localStorage.setItem(CHAVE_NOVIDADES, NOVIDADES.id)
    } catch {
      // sem armazenamento, volta a aparecer na próxima visita
    }
    setVisto(true)
  }

  if (!usuario || visto || !cookiesRespondidos) return null

  return (
    <Sheet
      open
      onClose={fechar}
      title="O que mudou"
      description="Novidades para os seus estudos."
      icon={<Sparkles className="h-5 w-5" aria-hidden="true" />}
      side="bottom"
      footer={
        <button type="button" className="qb-btn min-h-11 w-full" onClick={fechar}>
          Entendi
        </button>
      }
    >
      <ul className="space-y-3">
        {NOVIDADES.itens.map((item) => (
          <li key={item.titulo}>
            <p className="text-sm font-bold text-ink-900">{item.titulo}</p>
            <p className="text-[13px] leading-relaxed text-ink-600">{item.texto}</p>
          </li>
        ))}
      </ul>
    </Sheet>
  )
}
