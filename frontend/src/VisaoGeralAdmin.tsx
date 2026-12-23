import { useEffect, useState } from 'react'
import { AlertTriangle } from 'lucide-react'
import { api, type ResumoAdmin } from './api'
import { Card, StatCard } from './ui'

const reais = (centavos: number) =>
  (centavos / 100).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })

/** Visão geral do painel: pendências para tratar e números de operação. */
export default function VisaoGeralAdmin() {
  const [r, setR] = useState<ResumoAdmin | null>(null)
  const [falhou, setFalhou] = useState(false)

  useEffect(() => {
    api
      .adminResumo()
      .then(setR)
      .catch(() => setFalhou(true))
  }, [])

  if (falhou) {
    return <p className="text-sm text-ink-500">Não foi possível carregar o resumo agora.</p>
  }
  if (!r) {
    return <p className="text-sm text-ink-500">Carregando resumo…</p>
  }

  const pendencias = [
    { rotulo: 'reportes de erro', total: r.reportesAbertos, alvo: 'admin-reportes' },
    { rotulo: 'denúncias de comentários', total: r.denunciasAbertas, alvo: 'admin-denuncias' },
    { rotulo: 'assinaturas em atraso', total: r.emAtraso, alvo: 'admin-alunos' },
  ].filter((p) => p.total > 0)

  return (
    <section aria-label="Visão geral" className="space-y-3">
      {pendencias.length > 0 ? (
        <Card className="flex flex-wrap items-center gap-x-4 gap-y-2 border-accent-200 bg-accent-50 p-3.5">
          <span className="flex items-center gap-1.5 text-sm font-bold text-ink-900">
            <AlertTriangle className="h-4 w-4 text-accent-700" aria-hidden="true" />
            Pendências
          </span>
          {pendencias.map((p) => (
            <a
              key={p.alvo}
              href={`#${p.alvo}`}
              className="text-sm font-semibold text-brand-700 underline-offset-2 hover:underline"
            >
              {p.total} {p.rotulo}
            </a>
          ))}
        </Card>
      ) : (
        <p className="text-sm text-ink-500">Nenhuma pendência: reportes e denúncias em dia.</p>
      )}
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        <StatCard label="Receita mensal (estimada)" value={reais(r.receitaMensalCentavos)} hint="assinaturas pagas ativas" destaque />
        <StatCard label="Assinantes pagos" value={String(r.assinaturasPagas)} hint={r.porPlano.map((p) => `${p.ativas} ${p.plano}`).join(' · ') || 'nenhum ainda'} />
        <StatCard label="Novos alunos" value={String(r.novos7)} hint={`últimos 7 dias · ${r.novos30} em 30 dias`} />
        <StatCard label="Novas assinaturas" value={String(r.novasAssinaturas30)} hint={`últimos 30 dias · ${r.canceladas} canceladas`} />
      </div>
      <p className="text-xs text-ink-500">
        Banco: {r.questoesAtivas} questões ativas, {r.questoesInativas} fora de circulação. A receita é uma estimativa
        pelo preço dos planos, não uma conciliação com o PagBank.
      </p>
    </section>
  )
}
