import { addDays, hojeISO, inicioSemanaPagamento } from '@/lib/format'
import { Input, Segmented } from './ui'

export type Periodo = { inicio: string; fim: string; atalho: Atalho }
type Atalho = 'semana' | 'mes' | '30d' | 'custom'

export function periodoDe(atalho: Atalho): Periodo {
  const hoje = hojeISO()
  if (atalho === 'semana') {
    const inicio = inicioSemanaPagamento(hoje)
    return { inicio, fim: addDays(inicio, 6), atalho }
  }
  if (atalho === 'mes') {
    const [y, m] = hoje.split('-').map(Number)
    const ultimo = new Date(y, m, 0).getDate()
    return { inicio: `${y}-${String(m).padStart(2, '0')}-01`, fim: `${y}-${String(m).padStart(2, '0')}-${ultimo}`, atalho }
  }
  return { inicio: addDays(hoje, -29), fim: hoje, atalho }
}

export function PeriodoPicker({ value, onChange }: { value: Periodo; onChange: (p: Periodo) => void }) {
  return (
    <div className="flex flex-wrap items-center gap-2">
      <Segmented<Atalho>
        value={value.atalho}
        onChange={(a) => onChange(a === 'custom' ? { ...value, atalho: a } : periodoDe(a))}
        options={[
          { value: 'semana', label: 'Semana' },
          { value: 'mes', label: 'Mês' },
          { value: '30d', label: '30 dias' },
          { value: 'custom', label: 'Período' },
        ]}
      />
      {value.atalho === 'custom' && (
        <div className="flex items-center gap-2">
          <Input type="date" className="w-40" value={value.inicio} onChange={(e) => onChange({ ...value, inicio: e.target.value })} aria-label="Início" />
          <span className="text-stone-400">até</span>
          <Input type="date" className="w-40" value={value.fim} onChange={(e) => onChange({ ...value, fim: e.target.value })} aria-label="Fim" />
        </div>
      )}
    </div>
  )
}
