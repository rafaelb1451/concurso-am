import { useEffect, useState } from 'react'
import { Flag } from 'lucide-react'
import { api, type MotivoReporte } from './api'

const MOTIVOS: { id: MotivoReporte; rotulo: string }[] = [
  { id: 'GABARITO', rotulo: 'Gabarito errado' },
  { id: 'ENUNCIADO', rotulo: 'Erro no enunciado' },
  { id: 'ALTERNATIVAS', rotulo: 'Erro nas alternativas' },
  { id: 'COMENTARIO', rotulo: 'Comentário errado ou incompleto' },
  { id: 'DESATUALIZADA', rotulo: 'Lei mudou / questão desatualizada' },
  { id: 'OUTRO', rotulo: 'Outro problema' },
]

/** "Reportar erro": o aluno aponta um problema e a questão entra na fila do admin. */
export default function ReportarErro({ questaoId }: { questaoId: number }) {
  const [aberto, setAberto] = useState(false)
  const [motivo, setMotivo] = useState<MotivoReporte>('GABARITO')
  const [descricao, setDescricao] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [enviado, setEnviado] = useState(false)
  const [erro, setErro] = useState<string | null>(null)

  useEffect(() => {
    setAberto(false)
    setMotivo('GABARITO')
    setDescricao('')
    setEnviado(false)
    setErro(null)
  }, [questaoId])

  async function enviar() {
    if (motivo === 'OUTRO' && !descricao.trim()) {
      setErro('Descreva o problema encontrado.')
      return
    }
    setEnviando(true)
    setErro(null)
    try {
      await api.reportarQuestao(questaoId, motivo, descricao.trim())
      setEnviado(true)
      setAberto(false)
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível enviar agora.')
    } finally {
      setEnviando(false)
    }
  }

  if (enviado) {
    return (
      <p role="status" className="mt-3 text-xs font-medium text-ink-600">
        Obrigado! Recebemos o seu reporte e vamos revisar esta questão.
      </p>
    )
  }

  if (!aberto) {
    return (
      <button
        type="button"
        onClick={() => setAberto(true)}
        className="mt-3 inline-flex min-h-11 items-center gap-1.5 rounded-lg px-1 text-xs font-semibold text-ink-600 transition hover:text-brand-700"
      >
        <Flag className="h-3.5 w-3.5" aria-hidden="true" />
        Reportar erro nesta questão
      </button>
    )
  }

  return (
    <div className="mt-3 space-y-2 rounded-xl border border-ink-200 bg-surface p-3">
      <label className="qb-label" htmlFor={`motivo-${questaoId}`}>
        O que está errado?
      </label>
      <select
        id={`motivo-${questaoId}`}
        value={motivo}
        onChange={(e) => setMotivo(e.target.value as MotivoReporte)}
        className="w-full rounded-lg border border-ink-200 bg-surface px-3 py-2 text-sm"
      >
        {MOTIVOS.map((m) => (
          <option key={m.id} value={m.id}>
            {m.rotulo}
          </option>
        ))}
      </select>
      <label className="qb-label" htmlFor={`descricao-${questaoId}`}>
        Detalhes (opcional{motivo === 'OUTRO' ? ', obrigatório para "Outro"' : ''})
      </label>
      <textarea
        id={`descricao-${questaoId}`}
        value={descricao}
        maxLength={1000}
        rows={3}
        onChange={(e) => setDescricao(e.target.value)}
        placeholder="Ex.: pelo art. 7º, II, a correta seria a letra C."
        className="w-full rounded-lg border border-ink-200 bg-surface px-3 py-2 text-sm"
      />
      {erro ? (
        <p role="alert" className="text-xs font-medium text-err-700">
          {erro}
        </p>
      ) : null}
      <div className="flex flex-wrap gap-2">
        <button type="button" onClick={() => void enviar()} disabled={enviando} className="qb-btn">
          {enviando ? 'Enviando…' : 'Enviar reporte'}
        </button>
        <button type="button" onClick={() => setAberto(false)} className="qb-btn-ghost">
          Cancelar
        </button>
      </div>
    </div>
  )
}
