const brl = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })
const num = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 3 })

export const formatBRL = (v: number | null | undefined) => (v == null ? '—' : brl.format(v))
export const formatNum = (v: number | null | undefined) => (v == null ? '—' : num.format(v))

/** "2027-01-07" -> Date local, sem deslocamento de fuso. */
export function parseISODate(iso: string): Date {
  const [y, m, d] = iso.slice(0, 10).split('-').map(Number)
  return new Date(y, m - 1, d)
}

export function toISODate(d: Date): string {
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

export const addDays = (iso: string, n: number) => {
  const d = parseISODate(iso)
  d.setDate(d.getDate() + n)
  return toISODate(d)
}

export const hojeISO = () => toISODate(new Date())

export const formatData = (iso: string) => parseISODate(iso).toLocaleDateString('pt-BR')

export const formatDataCurta = (iso: string) =>
  parseISODate(iso).toLocaleDateString('pt-BR', { day: '2-digit', month: '2-digit' })

export const formatDiaSemana = (iso: string) =>
  parseISODate(iso).toLocaleDateString('pt-BR', { weekday: 'short' }).replace('.', '')

export const formatDataLonga = (iso: string) =>
  parseISODate(iso).toLocaleDateString('pt-BR', { weekday: 'long', day: 'numeric', month: 'long' })

export const formatDataHora = (iso: string) =>
  new Date(iso).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' })

export const TURNOS = [
  { tipo: 'MANHA', rotulo: 'Manhã' },
  { tipo: 'TARDE', rotulo: 'Intermédio' },
  { tipo: 'NOITE', rotulo: 'Noite' },
] as const

export const rotuloTurno = (t: string) => TURNOS.find((x) => x.tipo === t)?.rotulo ?? t

/** Variação percentual entre dois valores (nulo quando a base é zero). */
export function variacaoPercentual(atual: number, anterior: number): number | null {
  if (anterior === 0) return null
  return ((atual - anterior) / Math.abs(anterior)) * 100
}

/** Primeiro dia da semana de pagamento (quinta-feira) que contém a data. */
export function inicioSemanaPagamento(iso: string): string {
  const d = parseISODate(iso)
  const diff = (d.getDay() - 4 + 7) % 7
  d.setDate(d.getDate() - diff)
  return toISODate(d)
}
