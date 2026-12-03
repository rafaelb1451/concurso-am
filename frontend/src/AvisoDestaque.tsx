/**
 * Avisa quando o enunciado fala de termos sublinhados/destacados: a formatação da prova original
 * não sobrevive à extração do caderno, então o aluno precisa saber que não é falha dele.
 */
const DESTAQUE = /sublinhad|grifad|em negrito|em itálico|em destaque|destacad[oa]s?\b/i

export function temDestaquePerdido(enunciado: string): boolean {
  return DESTAQUE.test(enunciado)
}

export default function AvisoDestaque({ enunciado }: { enunciado: string }) {
  if (!temDestaquePerdido(enunciado)) return null
  return (
    <p className="mt-2 rounded-lg bg-ink-50 px-3 py-2 text-xs text-ink-600">
      Na prova original, os termos citados estavam sublinhados ou destacados. Esse destaque não aparece
      aqui: identifique-os pelo enunciado e pelas alternativas.
    </p>
  )
}
