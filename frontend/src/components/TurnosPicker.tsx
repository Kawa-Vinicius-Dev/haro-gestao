import { Minus, Plus, Sun, Sunset, Moon } from 'lucide-react'
import type { ConfiguracaoPagamento, TipoTurno } from '@/api/types'
import { formatBRL } from '@/lib/format'
import { mascararInteiro } from '@/lib/mask'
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

export function Stepper({ value, onChange, disabled, label, max = 500, atalhos = [5, 10] }: {
  value: number
  onChange: (v: number) => void
  disabled?: boolean
  label: string
  max?: number
  /** Botões de soma rápida (+5, +10): no fim do dia ninguém quer tocar 30 vezes no "+". */
  atalhos?: number[]
}) {
  const limitar = (v: number) => Math.max(0, Math.min(max, v))
  return (
    <div className="flex flex-wrap items-center gap-2">
      <button type="button" disabled={disabled || value <= 0} onClick={() => onChange(limitar(value - 1))}
        className="flex size-12 items-center justify-center rounded-2xl bg-white ring-1 ring-stone-300 transition active:scale-95 disabled:opacity-40" aria-label="Diminuir">
        <Minus className="size-5" />
      </button>
      <input
        type="text"
        inputMode="numeric"
        pattern="[0-9]*"
        aria-label={label}
        disabled={disabled}
        value={String(value)}
        onFocus={(e) => e.currentTarget.select()}
        onChange={(e) => onChange(limitar(Number(mascararInteiro(e.target.value, max) || 0)))}
        className="h-12 w-20 rounded-2xl border-0 text-center text-2xl font-bold tabular-nums ring-1 ring-stone-300 focus:ring-2 focus:ring-brand-500 focus:outline-none"
      />
      <button type="button" disabled={disabled || value >= max} onClick={() => onChange(limitar(value + 1))}
        className="flex size-12 items-center justify-center rounded-2xl bg-brand-600 text-white transition active:scale-95 disabled:opacity-40" aria-label="Aumentar">
        <Plus className="size-5" />
      </button>
      {atalhos.map((n) => (
        <button key={n} type="button" disabled={disabled || value >= max} onClick={() => onChange(limitar(value + n))}
          className="h-12 rounded-2xl px-3 text-sm font-semibold text-brand-700 ring-1 ring-brand-200 transition active:scale-95 disabled:opacity-40">
          +{n}
        </button>
      ))}
    </div>
  )
}
