import type { ReactNode } from 'react'
import { Lock } from 'lucide-react'
import type { FolhaSemanal } from '@/api/types'
import { formatDataHora } from '@/lib/format'

/** Aviso de semana fechada: turnos e vales dela ficam só leitura até o dono reabrir. */
export function SemanaFechadaAviso({ fechamento, acao }: { fechamento: NonNullable<FolhaSemanal['fechamento']>; acao?: ReactNode }) {
  return (
    <div role="status" className="mb-4 flex flex-wrap items-center gap-3 rounded-2xl bg-stone-100 px-4 py-3 text-sm text-stone-700 ring-1 ring-stone-200">
      <span className="flex size-8 shrink-0 items-center justify-center rounded-lg bg-white text-stone-600 ring-1 ring-stone-200"><Lock className="size-4" /></span>
      <div className="min-w-0 flex-1">
        <p className="font-semibold text-stone-900">Semana fechada</p>
        <p className="text-xs text-stone-500">Por {fechamento.fechadaPor} em {formatDataHora(fechamento.fechadaEm)}. Turnos e vales desta semana não podem mais ser alterados.</p>
      </div>
      {acao}
    </div>
  )
}
