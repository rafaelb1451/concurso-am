import { useEffect, useState } from 'react'
import { Flag, MessageSquare, Reply, ThumbsUp, Trash2 } from 'lucide-react'
import { api, type ComentarioQuestao } from './api'

const MAX = 1000

function quando(iso: string): string {
  const d = new Date(iso)
  return Number.isNaN(d.getTime()) ? '' : d.toLocaleDateString('pt-BR')
}

/** Comentários dos alunos na questão: gravados no servidor e visíveis a quem responder a mesma questão. */
export default function Comentarios({ questaoId }: { questaoId: number }) {
  const [lista, setLista] = useState<ComentarioQuestao[] | null>(null)
  const [texto, setTexto] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState<string | null>(null)
  const [respondendo, setRespondendo] = useState<number | null>(null)
  const [denunciando, setDenunciando] = useState<number | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)

  async function carregar() {
    try {
      setLista(await api.comentarios(questaoId))
    } catch {
      setLista([])
    }
  }

  useEffect(() => {
    let ativo = true
    setLista(null)
    setTexto('')
    setErro(null)
    setAviso(null)
    setRespondendo(null)
    setDenunciando(null)
    api
      .comentarios(questaoId)
      .then((l) => ativo && setLista(l))
      .catch(() => ativo && setLista([]))
    return () => {
      ativo = false
    }
  }, [questaoId])

  async function enviar(respostaDe?: number, conteudo = texto, limpar = () => setTexto('')) {
    if (!conteudo.trim()) {
      setErro('Escreva o comentário.')
      return
    }
    setEnviando(true)
    setErro(null)
    try {
      await api.comentar(questaoId, conteudo.trim(), respostaDe)
      limpar()
      setRespondendo(null)
      await carregar()
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível comentar agora.')
    } finally {
      setEnviando(false)
    }
  }

  async function curtir(id: number) {
    try {
      const r = await api.curtirComentario(id)
      setLista((l) => (l ?? []).map((c) => (c.id === id ? { ...c, curtidas: r.curtidas, curtiu: r.curtiu } : c)))
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível curtir.')
    }
  }

  async function denunciar(id: number, motivo: string) {
    try {
      await api.denunciarComentario(id, motivo)
      setLista((l) => (l ?? []).map((c) => (c.id === id ? { ...c, denunciado: true } : c)))
      setDenunciando(null)
      setAviso('Denúncia enviada. Obrigado por ajudar a manter os comentários úteis.')
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível denunciar.')
    }
  }

  async function apagar(id: number) {
    try {
      await api.apagarComentario(id)
      await carregar()
    } catch (e) {
      setErro(e instanceof Error ? e.message : 'Não foi possível apagar.')
    }
  }

  const principais = (lista ?? []).filter((c) => c.respostaDe === null)
  const respostasDe = (id: number) => (lista ?? []).filter((c) => c.respostaDe === id)

  function item(c: ComentarioQuestao, resposta = false) {
    return (
      <li key={c.id} className={`rounded-xl border border-ink-200 bg-surface p-3 ${resposta ? 'ml-4 sm:ml-6' : ''}`}>
        <div className="flex items-center justify-between gap-2 text-xs text-ink-600">
          <span>
            {c.removido ? null : (
              <>
                <strong className="font-semibold text-ink-800">{c.autor}</strong> ·{' '}
              </>
            )}
            {quando(c.criadoEm)}
          </span>
          {c.podeApagar ? (
            <button
              type="button"
              onClick={() => void apagar(c.id)}
              aria-label="Apagar comentário"
              className="inline-flex min-h-8 items-center gap-1 text-ink-500 hover:text-err-700"
            >
              <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
              Apagar
            </button>
          ) : null}
        </div>
        <p className="mt-1 whitespace-pre-line break-words text-sm leading-relaxed text-ink-800">{c.texto}</p>
        <div className={`mt-1 flex-wrap items-center gap-3 text-xs ${c.removido ? 'hidden' : 'flex'}`}>
          <button
            type="button"
            onClick={() => void curtir(c.id)}
            aria-pressed={c.curtiu}
            aria-label={c.curtiu ? 'Remover curtida' : 'Curtir comentário'}
            className={`inline-flex min-h-8 items-center gap-1 font-semibold ${
              c.curtiu ? 'text-brand-700' : 'text-ink-500 hover:text-brand-700'
            }`}
          >
            <ThumbsUp className="h-3.5 w-3.5" aria-hidden="true" />
            {c.curtidas > 0 ? c.curtidas : 'Curtir'}
          </button>
          <button
            type="button"
            onClick={() => setRespondendo(respondendo === c.id ? null : c.id)}
            className="inline-flex min-h-8 items-center gap-1 font-semibold text-ink-500 hover:text-brand-700"
          >
            <Reply className="h-3.5 w-3.5" aria-hidden="true" />
            Responder
          </button>
          {!c.meu ? (
            c.denunciado ? (
              <span className="text-ink-500">Denunciado</span>
            ) : (
              <button
                type="button"
                onClick={() => setDenunciando(denunciando === c.id ? null : c.id)}
                className="inline-flex min-h-8 items-center gap-1 text-ink-500 hover:text-err-700"
              >
                <Flag className="h-3.5 w-3.5" aria-hidden="true" />
                Denunciar
              </button>
            )
          ) : null}
        </div>
        {denunciando === c.id ? <FormDenuncia onEnviar={(m) => void denunciar(c.id, m)} onCancelar={() => setDenunciando(null)} /> : null}
        {respondendo === c.id ? (
          <FormResposta
            enviando={enviando}
            onEnviar={(t, limpar) => void enviar(c.id, t, limpar)}
            onCancelar={() => setRespondendo(null)}
          />
        ) : null}
      </li>
    )
  }

  return (
    <section aria-label="Comentários dos alunos">
      <h2 className="flex items-center gap-1.5 text-sm font-bold text-ink-900">
        <MessageSquare className="h-4 w-4" aria-hidden="true" />
        Comentários dos alunos{principais.length > 0 ? ` (${principais.length})` : ''}
      </h2>
      <label className="qb-label mt-2 block" htmlFor={`comentario-${questaoId}`}>
        Deixe seu comentário
      </label>
      <textarea
        id={`comentario-${questaoId}`}
        value={texto}
        maxLength={MAX}
        rows={3}
        onChange={(e) => setTexto(e.target.value)}
        placeholder="Compartilhe um macete, o fundamento ou como você chegou à resposta."
        className="w-full rounded-lg border border-ink-200 bg-surface px-3 py-2 text-sm"
      />
      <div className="mt-1 flex items-center justify-between gap-2">
        <span className="text-[11px] text-ink-500">
          {texto.length}/{MAX} · aparece com seu primeiro nome
        </span>
        <button type="button" onClick={() => void enviar()} disabled={enviando} className="qb-btn">
          {enviando ? 'Enviando…' : 'Comentar'}
        </button>
      </div>
      {erro ? (
        <p role="alert" className="mt-1 text-xs font-medium text-err-700">
          {erro}
        </p>
      ) : null}
      {aviso ? (
        <p role="status" className="mt-1 text-xs font-medium text-ink-600">
          {aviso}
        </p>
      ) : null}
      {principais.length > 0 ? (
        <ul className="mt-3 space-y-2">
          {principais.map((c) => (
            <li key={c.id} className="list-none">
              <ul className="space-y-2">
                {item(c)}
                {respostasDe(c.id).map((r) => item(r, true))}
              </ul>
            </li>
          ))}
        </ul>
      ) : lista ? (
        <p className="mt-3 text-xs text-ink-500">Ainda não há comentários. Seja o primeiro.</p>
      ) : null}
    </section>
  )
}

function FormResposta({
  enviando,
  onEnviar,
  onCancelar,
}: {
  enviando: boolean
  onEnviar: (texto: string, limpar: () => void) => void
  onCancelar: () => void
}) {
  const [t, setT] = useState('')
  return (
    <div className="mt-2 space-y-2">
      <textarea
        aria-label="Sua resposta"
        value={t}
        maxLength={MAX}
        rows={2}
        onChange={(e) => setT(e.target.value)}
        className="w-full rounded-lg border border-ink-200 bg-surface px-3 py-2 text-sm"
      />
      <div className="flex gap-2">
        <button type="button" disabled={enviando} onClick={() => onEnviar(t, () => setT(''))} className="qb-btn">
          {enviando ? 'Enviando…' : 'Enviar resposta'}
        </button>
        <button type="button" onClick={onCancelar} className="qb-btn-ghost">
          Cancelar
        </button>
      </div>
    </div>
  )
}

function FormDenuncia({ onEnviar, onCancelar }: { onEnviar: (motivo: string) => void; onCancelar: () => void }) {
  const [m, setM] = useState('')
  return (
    <div className="mt-2 space-y-2">
      <input
        aria-label="Motivo da denúncia"
        value={m}
        maxLength={300}
        onChange={(e) => setM(e.target.value)}
        placeholder="Por que este comentário é inadequado? (opcional)"
        className="w-full rounded-lg border border-ink-200 bg-surface px-3 py-2 text-sm"
      />
      <div className="flex gap-2">
        <button type="button" onClick={() => onEnviar(m)} className="qb-btn">
          Enviar denúncia
        </button>
        <button type="button" onClick={onCancelar} className="qb-btn-ghost">
          Cancelar
        </button>
      </div>
    </div>
  )
}
