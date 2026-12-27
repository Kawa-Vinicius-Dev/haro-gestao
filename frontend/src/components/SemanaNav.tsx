import { ChevronLeft, ChevronRight } from 'lucide-react'
import { addDays, formatDataCurta, hojeISO, inicioSemanaPagamento } from '@/lib/format'

/** Navega entre semanas de pagamento (quinta a quarta). `inicio` é sempre uma quinta-feira. */
export function SemanaNav({ inicio, onChange }: { inicio: string; onChange: (inicio: string) => void }) {
  const atual = inicioSemanaPagamento(hojeISO())
  return (
    <div className="inline-flex items-center gap-1 rounded-2xl bg-white p-1 ring-1 ring-stone-200">
      <button className="rounded-xl p-2 hover:bg-stone-100" onClick={() => onChange(addDays(inicio, -7))} aria-label="Semana anterior"><ChevronLeft className="size-5" /></button>
      <span className="min-w-36 text-center text-sm font-semibold tabular-nums">{formatDataCurta(inicio)} – {formatDataCurta(addDays(inicio, 6))}</span>
      <button className="rounded-xl p-2 hover:bg-stone-100 disabled:opacity-30" disabled={inicio >= atual} onClick={() => onChange(addDays(inicio, 7))} aria-label="Próxima semana"><ChevronRight className="size-5" /></button>
    </div>
  )
}
