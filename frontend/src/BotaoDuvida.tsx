import { useEffect, useState } from 'react'
import { CircleHelp } from 'lucide-react'
import { api } from './api'

/**
 * "Tive dúvida" autônomo (para telas que não controlam a sessão, como a Fixação): consulta o
 * estado da questão e alterna a marcação, que alimenta o filtro Dúvida do modo Revisão.
 */
export default function BotaoDuvida({ questaoId, className = '' }: { questaoId: number; className?: string }) {
  const [duvida, setDuvida] = useState(false)

  useEffect(() => {
    let ativo = true
    setDuvida(false)
    api
      .duvidasDasQuestoes([questaoId])
      .then((r) => ativo && Array.isArray(r?.ids) && setDuvida(r.ids.includes(questaoId)))
      .catch(() => undefined)
    return () => {
      ativo = false
    }
  }, [questaoId])

  function alternar() {
    const novo = !duvida
    setDuvida(novo)
    api.marcarDuvida(questaoId, novo).catch(() => setDuvida(!novo))
  }

  return (
    <button
      type="button"
      onClick={alternar}
      aria-pressed={duvida}
      title="Guarda a questão no filtro Dúvida do modo Revisão"
      className={`inline-flex min-h-11 items-center gap-1.5 rounded-xl border px-3 text-xs font-semibold transition ${
        duvida
          ? 'border-accent-400 bg-accent-100 text-accent-900'
          : 'border-ink-200 bg-surface text-ink-700 hover:border-ink-300 hover:bg-ink-50'
      } ${className}`}
    >
      <CircleHelp className="h-4 w-4" aria-hidden="true" />
      {duvida ? 'Marquei dúvida' : 'Tive dúvida'}
    </button>
  )
}
