import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { ChevronLeft, ChevronRight } from 'lucide-react'
import { api } from '@/api/client'
import type { GanhoMensal } from '@/api/types'
import { Card, EmptyState, ErrorBox, ListSkeleton, PageHeader, Stat, StatusBadge } from '@/components/ui'
import { formatBRL, formatDataCurta, formatDiaSemana, rotuloTurno } from '@/lib/format'

function mesAtual() {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
}

function deslocar(mes: string, n: number) {
  const [y, m] = mes.split('-').map(Number)
  const d = new Date(y, m - 1 + n, 1)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
}

export function GanhosPage() {
  const [mes, setMes] = useState(mesAtual)
  const q = useQuery({ queryKey: ['motoboy', 'ganhos', mes], queryFn: () => api.get<GanhoMensal>('/motoboy/ganhos', { mes }) })
  const [y, m] = mes.split('-').map(Number)
  const nomeMes = new Date(y, m - 1, 1).toLocaleDateString('pt-BR', { month: 'long', year: 'numeric' })

  return (
    <div className="mx-auto max-w-xl">
      <PageHeader title="Meus ganhos" />
      <div className="mb-4 flex items-center justify-between rounded-2xl bg-white p-2 ring-1 ring-stone-200">
        <button className="rounded-xl p-2 hover:bg-stone-100" onClick={() => setMes(deslocar(mes, -1))} aria-label="Mês anterior"><ChevronLeft /></button>
        <span className="font-semibold capitalize">{nomeMes}</span>
        <button className="rounded-xl p-2 hover:bg-stone-100 disabled:opacity-30" disabled={mes >= mesAtual()} onClick={() => setMes(deslocar(mes, 1))} aria-label="Próximo mês"><ChevronRight /></button>
      </div>
      {q.isPending ? <ListSkeleton /> : q.error ? <ErrorBox error={q.error} onRetry={() => q.refetch()} /> : (
        <div className="flex flex-col gap-4">
          <div className="grid grid-cols-2 gap-3">
            <Stat label="Total do mês" value={formatBRL(q.data.total)} tone="good" className="col-span-2" />
            <Stat label="Turnos" value={formatBRL(q.data.valorTurnos)} hint={`${q.data.diasTrabalhados} dias trabalhados`} />
            <Stat label="Entregas" value={q.data.entregas} hint={formatBRL(q.data.valorEntregas)} />
          </div>
          {q.data.jornadas.length === 0 ? (
            <EmptyState title="Nenhum registro neste mês" />
          ) : (
            <Card padded={false} className="divide-y divide-stone-100">
              {q.data.jornadas.map((j) => (
                <div key={j.id} className="flex items-center gap-3 px-4 py-3">
                  <div className="w-12 text-center">
                    <p className="text-xs uppercase text-stone-500">{formatDiaSemana(j.data)}</p>
                    <p className="font-semibold">{formatDataCurta(j.data)}</p>
                  </div>
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-sm">{j.turnos.map((t) => rotuloTurno(t.tipo)).join(' + ')}</p>
                    <p className="text-xs text-stone-500">{j.quantidadeEntregas} entregas</p>
                  </div>
                  <div className="text-right">
                    <p className="font-semibold">{formatBRL(j.valorTotal)}</p>
                    {j.status !== 'APROVADO' && <StatusBadge status={j.status} />}
                  </div>
                </div>
              ))}
            </Card>
          )}
        </div>
      )}
    </div>
  )
}
