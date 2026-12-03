import { Minus, Plus, Sun, Sunset, Moon } from 'lucide-react'
import type { ConfiguracaoPagamento, TipoTurno } from '@/api/types'
import { formatBRL } from '@/lib/format'
import { cx } from './ui'

const META: Record<TipoTurno, { rotulo: string; icon: typeof Sun; campo: keyof ConfiguracaoPagamento }> = {
  MANHA: { rotulo: 'Manhã', icon: Sun, campo: 'valorManha' },
  TARDE: { rotulo: 'Intermédio', icon: Sunset, campo: 'valorTarde' },
  NOITE: { rotulo: 'Noite', icon: Moon, campo: 'valorNoite' },
}

export function TurnosPicker({ value, onChange, config, disabled }: {
  value: TipoTurno[]
  onChange: (v: TipoTurno[]) => void
  config?: ConfiguracaoPagamento
  disabled?: boolean
}) {
  const toggle = (t: TipoTurno) => onChange(value.includes(t) ? value.filter((x) => x !== t) : [...value, t])
  return (
    <div className="grid grid-cols-3 gap-2">
      {(Object.keys(META) as TipoTurno[]).map((t) => {
        const { rotulo, icon: Icon, campo } = META[t]
        const ativo = value.includes(t)
        return (
          <button
            key={t}
            type="button"
            disabled={disabled}
            aria-pressed={ativo}
            onClick={() => toggle(t)}
            className={cx(
              'flex flex-col items-center gap-1 rounded-2xl px-2 py-4 ring-2 transition disabled:opacity-60',
              ativo ? 'bg-brand-600 text-white ring-brand-600' : 'bg-white text-stone-700 ring-stone-200 hover:ring-stone-300',
            )}
          >
            <Icon className="size-6" />
            <span className="text-sm font-semibold">{rotulo}</span>
            {config && <span className={cx('text-xs', ativo ? 'text-white/80' : 'text-stone-500')}>{formatBRL(config[campo])}</span>}
          </button>
        )
      })}
    </div>
  )
}

export function Stepper({ value, onChange, disabled, label }: { value: number; onChange: (v: number) => void; disabled?: boolean; label: string }) {
  return (
    <div className="flex items-center gap-3">
      <button type="button" disabled={disabled || value <= 0} onClick={() => onChange(Math.max(0, value - 1))}
        className="flex size-12 items-center justify-center rounded-2xl bg-white ring-1 ring-stone-300 disabled:opacity-40" aria-label="Diminuir">
        <Minus className="size-5" />
      </button>
      <input
        type="number"
        inputMode="numeric"
        aria-label={label}
        min={0}
        max={500}
        disabled={disabled}
        value={value}
        onChange={(e) => onChange(Math.max(0, Math.min(500, Number(e.target.value) || 0)))}
        className="h-12 w-24 rounded-2xl border-0 text-center text-2xl font-bold tabular-nums ring-1 ring-stone-300 focus:ring-2 focus:ring-brand-500 focus:outline-none"
      />
      <button type="button" disabled={disabled} onClick={() => onChange(Math.min(500, value + 1))}
        className="flex size-12 items-center justify-center rounded-2xl bg-brand-600 text-white disabled:opacity-40" aria-label="Aumentar">
        <Plus className="size-5" />
      </button>
    </div>
  )
}
