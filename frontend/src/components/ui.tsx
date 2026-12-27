import {
  forwardRef, useEffect, useId, useRef, type ButtonHTMLAttributes, type InputHTMLAttributes, type ReactElement,
  type ReactNode, type SelectHTMLAttributes, type TextareaHTMLAttributes, cloneElement, isValidElement,
} from 'react'
import { createPortal } from 'react-dom'
import { AlertCircle, ChevronDown, Inbox, Loader2, X } from 'lucide-react'
import type { Status } from '@/api/types'

export function cx(...classes: (string | false | null | undefined)[]) {
  return classes.filter(Boolean).join(' ')
}

/* ------------------------------------------------------------------ Botões */

type Variant = 'primary' | 'secondary' | 'ghost' | 'danger' | 'success' | 'dark'

const variants: Record<Variant, string> = {
  primary: 'bg-brand-600 text-white shadow-sm shadow-brand-900/10 hover:bg-brand-700 active:bg-brand-800',
  secondary: 'bg-white text-stone-800 ring-1 ring-inset ring-stone-200 hover:bg-stone-50 active:bg-stone-100',
  ghost: 'text-stone-700 hover:bg-stone-100 active:bg-stone-200',
  danger: 'bg-red-600 text-white shadow-sm hover:bg-red-700 active:bg-red-800',
  success: 'bg-emerald-600 text-white shadow-sm hover:bg-emerald-700 active:bg-emerald-800',
  dark: 'bg-stone-900 text-white shadow-sm hover:bg-stone-800 active:bg-stone-950',
}

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: Variant
  size?: 'sm' | 'md' | 'lg'
  loading?: boolean
  icon?: ReactNode
}

export function Button({ variant = 'primary', size = 'md', loading, icon, className, children, disabled, type = 'button', ...rest }: ButtonProps) {
  const sizes = { sm: 'h-9 px-3 text-sm gap-1.5', md: 'h-11 px-4 text-sm gap-2', lg: 'h-13 px-5 text-base gap-2' }
  return (
    <button
      type={type}
      className={cx(
        'inline-flex select-none items-center justify-center rounded-xl font-semibold transition duration-150',
        'focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand-500',
        'disabled:pointer-events-none disabled:opacity-50',
        variants[variant],
        sizes[size],
        className,
      )}
      disabled={disabled || loading}
      aria-busy={loading || undefined}
      {...rest}
    >
      {loading ? <Loader2 className="size-4 animate-spin" /> : icon}
      {children}
    </button>
  )
}

/** Botão só com ícone (ações de linha). `label` vira aria-label e tooltip. */
export function IconButton({ label, tone = 'default', className, children, ...rest }: ButtonHTMLAttributes<HTMLButtonElement> & { label: string; tone?: 'default' | 'danger' | 'success' }) {
  const tones = {
    default: 'text-stone-500 hover:bg-stone-100 hover:text-stone-800',
    danger: 'text-stone-400 hover:bg-red-50 hover:text-red-600',
    success: 'text-emerald-600 hover:bg-emerald-50',
  }
  return (
    <button type="button" aria-label={label} title={label}
      className={cx('inline-flex size-9 items-center justify-center rounded-lg transition focus-visible:outline-2 focus-visible:outline-brand-500 disabled:opacity-40', tones[tone], className)}
      {...rest}>
      {children}
    </button>
  )
}

/* ------------------------------------------------------------------ Estrutura */

export function Card({ className, children, padded = true }: { className?: string; children: ReactNode; padded?: boolean }) {
  return <div className={cx('rounded-2xl bg-white shadow-xs ring-1 ring-stone-200/80', padded && 'p-4 sm:p-5', className)}>{children}</div>
}

export function CardHeader({ title, subtitle, actions, icon }: { title: ReactNode; subtitle?: ReactNode; actions?: ReactNode; icon?: ReactNode }) {
  return (
    <div className="mb-3 flex items-start justify-between gap-3">
      <div className="flex min-w-0 items-center gap-2.5">
        {icon && <span className="flex size-8 shrink-0 items-center justify-center rounded-lg bg-stone-100 text-stone-600">{icon}</span>}
        <div className="min-w-0">
          <h2 className="font-semibold text-stone-900">{title}</h2>
          {subtitle && <p className="text-xs text-stone-500">{subtitle}</p>}
        </div>
      </div>
      {actions}
    </div>
  )
}

export function PageHeader({ title, subtitle, actions, back }: { title: string; subtitle?: ReactNode; actions?: ReactNode; back?: ReactNode }) {
  return (
    <div className="mb-5 flex flex-wrap items-end justify-between gap-3 sm:mb-6">
      <div className="min-w-0">
        {back}
        <h1 className="text-[1.6rem] leading-tight font-bold tracking-tight text-stone-900">{title}</h1>
        {subtitle && <p className="mt-1 text-sm text-stone-500">{subtitle}</p>}
      </div>
      {actions && <div className="flex flex-wrap items-center gap-2">{actions}</div>}
    </div>
  )
}

/* ------------------------------------------------------------------ Formulário */

/**
 * Rótulo + campo + ajuda/erro. Liga o rótulo ao campo (htmlFor/id) e o erro ao campo
 * (aria-invalid/aria-describedby) quando o filho é um único elemento.
 */
export function Field({ label, error, hint, children, required, className }: { label: ReactNode; error?: string | false; hint?: ReactNode; children: ReactNode; required?: boolean; className?: string }) {
  const id = useId()
  const descId = `${id}-desc`
  const temDesc = Boolean(error || hint)
  const filho = isValidElement(children)
    ? cloneElement(children as ReactElement<Record<string, unknown>>, {
        id: (children.props as { id?: string }).id ?? id,
        'aria-invalid': error ? true : undefined,
        'aria-describedby': temDesc ? descId : undefined,
      })
    : children
  return (
    <div className={className}>
      <label htmlFor={id} className="mb-1.5 block text-sm font-medium text-stone-700">
        {label}
        {required && <span className="ml-0.5 text-brand-600">*</span>}
      </label>
      {filho}
      {error ? (
        <p id={descId} className="mt-1.5 flex items-center gap-1 text-xs font-medium text-red-600"><AlertCircle className="size-3.5" />{error}</p>
      ) : hint ? (
        <p id={descId} className="mt-1.5 text-xs text-stone-500">{hint}</p>
      ) : null}
    </div>
  )
}

export const inputBase =
  'w-full rounded-xl border-0 bg-white px-3.5 text-base text-stone-900 shadow-xs ring-1 ring-inset ring-stone-300 transition placeholder:text-stone-400 ' +
  'focus:ring-2 focus:ring-brand-500 focus:outline-none disabled:bg-stone-50 disabled:text-stone-500 ' +
  'aria-[invalid=true]:ring-red-400 aria-[invalid=true]:focus:ring-red-500 sm:text-sm'

export const Input = forwardRef<HTMLInputElement, InputHTMLAttributes<HTMLInputElement>>(function Input({ className, ...rest }, ref) {
  return <input ref={ref} className={cx(inputBase, 'h-11', className)} {...rest} />
})

export function Select({ className, children, ...rest }: SelectHTMLAttributes<HTMLSelectElement>) {
  return (
    <div className="relative">
      <select className={cx(inputBase, 'h-11 appearance-none pr-9', className)} {...rest}>
        {children}
      </select>
      <ChevronDown className="pointer-events-none absolute top-1/2 right-3 size-4 -translate-y-1/2 text-stone-400" />
    </div>
  )
}

export function Textarea({ className, ...rest }: TextareaHTMLAttributes<HTMLTextAreaElement>) {
  return <textarea className={cx(inputBase, 'min-h-20 py-2.5', className)} {...rest} />
}

/** Interruptor acessível (role=switch). */
export function Switch({ checked, onChange, label, description }: { checked: boolean; onChange: (v: boolean) => void; label: ReactNode; description?: ReactNode }) {
  return (
    <button type="button" role="switch" aria-checked={checked} onClick={() => onChange(!checked)}
      className="flex w-full items-center justify-between gap-4 rounded-xl px-1 py-1 text-left">
      <span>
        <span className="block text-sm font-medium text-stone-800">{label}</span>
        {description && <span className="block text-xs text-stone-500">{description}</span>}
      </span>
      <span className={cx('relative inline-flex h-6 w-11 shrink-0 rounded-full transition', checked ? 'bg-brand-600' : 'bg-stone-300')}>
        <span className={cx('absolute top-0.5 size-5 rounded-full bg-white shadow transition', checked ? 'left-5.5' : 'left-0.5')} />
      </span>
    </button>
  )
}

/* ------------------------------------------------------------------ Status e números */

const statusStyle: Record<Status, string> = {
  PENDENTE: 'bg-amber-50 text-amber-800 ring-amber-200',
  APROVADO: 'bg-emerald-50 text-emerald-700 ring-emerald-200',
  REJEITADO: 'bg-red-50 text-red-700 ring-red-200',
}
const statusDot: Record<Status, string> = { PENDENTE: 'bg-amber-500', APROVADO: 'bg-emerald-500', REJEITADO: 'bg-red-500' }
const statusRotulo: Record<Status, string> = { PENDENTE: 'Pendente', APROVADO: 'Aprovado', REJEITADO: 'Rejeitado' }

export function StatusBadge({ status }: { status: Status }) {
  return (
    <Badge className={statusStyle[status]}>
      <span className={cx('size-1.5 rounded-full', statusDot[status])} />
      {statusRotulo[status]}
    </Badge>
  )
}

export function Badge({ className, children }: { className?: string; children: ReactNode }) {
  return (
    <span className={cx('inline-flex items-center gap-1.5 rounded-full px-2 py-0.5 text-xs font-medium whitespace-nowrap ring-1 ring-inset', className ?? 'bg-stone-100 text-stone-700 ring-stone-200')}>
      {children}
    </span>
  )
}

type Tone = 'default' | 'good' | 'bad' | 'warn' | 'brand'

export function Stat({ label, value, hint, tone = 'default', icon, className }: { label: string; value: ReactNode; hint?: ReactNode; tone?: Tone; icon?: ReactNode; className?: string }) {
  const tones: Record<Tone, string> = { default: 'text-stone-900', good: 'text-emerald-700', bad: 'text-red-700', warn: 'text-amber-700', brand: 'text-brand-700' }
  const iconTones: Record<Tone, string> = { default: 'bg-stone-100 text-stone-600', good: 'bg-emerald-50 text-emerald-600', bad: 'bg-red-50 text-red-600', warn: 'bg-amber-50 text-amber-600', brand: 'bg-brand-50 text-brand-600' }
  return (
    <Card className={cx('flex flex-col gap-1.5', className)}>
      <div className="flex items-start justify-between gap-2 text-sm text-stone-500">
        <span className="leading-snug">{label}</span>
        {icon && <span className={cx('flex size-8 shrink-0 items-center justify-center rounded-lg', iconTones[tone])}>{icon}</span>}
      </div>
      <div className={cx('text-2xl font-bold tracking-tight tabular-nums', tones[tone])}>{value}</div>
      {hint && <div className="text-xs text-stone-500">{hint}</div>}
    </Card>
  )
}

/* ------------------------------------------------------------------ Estados */

export function Spinner({ label = 'Carregando…' }: { label?: string }) {
  return (
    <div className="flex items-center justify-center gap-2 py-12 text-sm text-stone-500" role="status">
      <Loader2 className="size-5 animate-spin" /> {label}
    </div>
  )
}

export function Skeleton({ className }: { className?: string }) {
  return <div className={cx('animate-pulse rounded-lg bg-stone-200/70', className)} />
}

/** Esqueleto de lista: dá a forma da tela enquanto carrega, em vez de um spinner solto. */
export function ListSkeleton({ rows = 4 }: { rows?: number }) {
  return (
    <Card padded={false} className="divide-y divide-stone-100" >
      <span className="sr-only" role="status">Carregando…</span>
      {Array.from({ length: rows }, (_, i) => (
        <div key={i} className="flex items-center gap-3 px-4 py-3.5">
          <Skeleton className="size-9 rounded-full" />
          <div className="flex-1 space-y-2">
            <Skeleton className="h-3.5 w-2/5" />
            <Skeleton className="h-3 w-1/4" />
          </div>
          <Skeleton className="h-5 w-16" />
        </div>
      ))}
    </Card>
  )
}

export function StatsSkeleton({ count = 4 }: { count?: number }) {
  return (
    <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
      {Array.from({ length: count }, (_, i) => (
        <Card key={i} className="space-y-3">
          <Skeleton className="h-3.5 w-1/2" />
          <Skeleton className="h-7 w-3/4" />
        </Card>
      ))}
    </div>
  )
}

export function EmptyState({ icon, title, children, action }: { icon?: ReactNode; title: string; children?: ReactNode; action?: ReactNode }) {
  return (
    <div className="flex flex-col items-center gap-2 rounded-2xl border border-dashed border-stone-300 bg-white/50 px-6 py-12 text-center">
      <div className="mb-1 flex size-12 items-center justify-center rounded-full bg-stone-100 text-stone-400">{icon ?? <Inbox className="size-6" />}</div>
      <p className="font-semibold text-stone-800">{title}</p>
      {children && <div className="max-w-sm text-sm text-stone-500">{children}</div>}
      {action && <div className="mt-2">{action}</div>}
    </div>
  )
}

export function ErrorBox({ error, onRetry }: { error: unknown; onRetry?: () => void }) {
  if (!error) return null
  const e = error as { message?: string; errors?: string[] }
  return (
    <div className="flex gap-3 rounded-xl bg-red-50 px-4 py-3 text-sm text-red-800 ring-1 ring-red-200" role="alert">
      <AlertCircle className="mt-0.5 size-4 shrink-0" />
      <div className="flex-1">
        <p className="font-medium">{e.message ?? 'Algo deu errado.'}</p>
        {e.errors && e.errors.length > 0 && (
          <ul className="mt-1 list-disc pl-5 text-xs">
            {e.errors.map((m) => <li key={m}>{m}</li>)}
          </ul>
        )}
        {onRetry && <button type="button" onClick={onRetry} className="mt-1 text-xs font-semibold underline">Tentar de novo</button>}
      </div>
    </div>
  )
}

/* ------------------------------------------------------------------ Sheet / modal */

let travas = 0

/**
 * Enquanto algum painel estiver aberto (suporta empilhados): trava a rolagem da página e deixa o
 * app por trás "inert", para leitor de tela e Tab não saírem do painel.
 */
function useTravaFundo(ativo: boolean) {
  useEffect(() => {
    if (!ativo) return
    const app = document.getElementById('root')
    if (travas++ === 0) {
      document.body.style.overflow = 'hidden'
      app?.setAttribute('inert', '')
    }
    return () => {
      if (--travas === 0) {
        document.body.style.overflow = ''
        app?.removeAttribute('inert')
      }
    }
  }, [ativo])
}

/**
 * Painel que sobe de baixo no celular e vira modal centralizado no desktop.
 * Fecha com Esc, prende o foco dentro dele e devolve o foco a quem abriu.
 */
export function Sheet({ open, onClose, title, description, children, footer, size = 'md' }: {
  open: boolean
  onClose: () => void
  title: string
  description?: ReactNode
  children: ReactNode
  footer?: ReactNode
  size?: 'md' | 'lg'
}) {
  const painel = useRef<HTMLDivElement>(null)
  const tituloId = useId()
  useTravaFundo(open)

  useEffect(() => {
    if (!open) return
    const anterior = document.activeElement as HTMLElement | null
    const el = painel.current
    // Foca o primeiro campo (ou o painel) depois da animação de entrada.
    const t = window.setTimeout(() => {
      const alvo = el?.querySelector<HTMLElement>('[autofocus], input:not([type=hidden]):not([disabled]), select, textarea')
      ;(alvo ?? el)?.focus({ preventScroll: true })
    }, 30)

    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.stopPropagation()
        onClose()
      }
      if (e.key === 'Tab' && el) {
        const focaveis = el.querySelectorAll<HTMLElement>('a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])')
        if (focaveis.length === 0) return
        const primeiro = focaveis[0]
        const ultimo = focaveis[focaveis.length - 1]
        if (e.shiftKey && document.activeElement === primeiro) {
          e.preventDefault()
          ultimo.focus()
        } else if (!e.shiftKey && document.activeElement === ultimo) {
          e.preventDefault()
          primeiro.focus()
        }
      }
    }
    document.addEventListener('keydown', onKey)
    return () => {
      window.clearTimeout(t)
      document.removeEventListener('keydown', onKey)
      anterior?.focus?.({ preventScroll: true })
    }
  }, [open, onClose])

  if (!open) return null
  return createPortal(
    <div className="fixed inset-0 z-50 flex items-end justify-center sm:items-center sm:p-4">
      <div className="animate-fade-in absolute inset-0 bg-stone-950/45 backdrop-blur-[2px]" onClick={onClose} aria-hidden="true" />
      <div
        ref={painel}
        role="dialog"
        aria-modal="true"
        aria-labelledby={tituloId}
        tabIndex={-1}
        className={cx(
          'animate-sheet-in relative flex max-h-[92dvh] w-full flex-col rounded-t-3xl bg-white shadow-2xl outline-none sm:rounded-2xl',
          size === 'lg' ? 'sm:max-w-2xl' : 'sm:max-w-lg',
        )}
      >
        <div className="mx-auto mt-2 h-1 w-10 rounded-full bg-stone-300 sm:hidden" aria-hidden="true" />
        <div className="flex items-start justify-between gap-3 px-5 pt-3 pb-3 sm:pt-5">
          <div>
            <h2 id={tituloId} className="text-lg font-semibold text-stone-900">{title}</h2>
            {description && <p className="mt-0.5 text-sm text-stone-500">{description}</p>}
          </div>
          <IconButton label="Fechar" onClick={onClose} className="-mt-1 -mr-2"><X className="size-5" /></IconButton>
        </div>
        <div className="overflow-y-auto overscroll-contain px-5 pb-5">{children}</div>
        {footer && <div className="pb-safe-3 flex gap-2 border-t border-stone-100 bg-stone-50/60 px-5 pt-3 sm:rounded-b-2xl">{footer}</div>}
      </div>
    </div>,
    document.body,
  )
}

/* ------------------------------------------------------------------ Seleção */

export function Segmented<T extends string>({ value, onChange, options, size = 'md', full }: {
  value: T
  onChange: (v: T) => void
  options: { value: T; label: ReactNode }[]
  size?: 'sm' | 'md'
  full?: boolean
}) {
  return (
    <div role="radiogroup" className={cx('inline-flex rounded-xl bg-stone-200/60 p-1', full && 'flex w-full')}>
      {options.map((o) => (
        <button
          key={o.value}
          type="button"
          role="radio"
          aria-checked={value === o.value}
          onClick={() => onChange(o.value)}
          className={cx(
            'rounded-lg font-medium whitespace-nowrap transition',
            size === 'sm' ? 'px-2.5 py-1 text-xs' : 'px-3 py-1.5 text-sm',
            full && 'flex-1',
            value === o.value ? 'bg-white text-stone-900 shadow-sm' : 'text-stone-600 hover:text-stone-900',
          )}
        >
          {o.label}
        </button>
      ))}
    </div>
  )
}

/** Avatar com as iniciais do nome, com cor estável por pessoa. */
export function Avatar({ nome, className }: { nome: string; className?: string }) {
  const iniciais = nome.trim().split(/\s+/).slice(0, 2).map((p) => p[0]?.toUpperCase()).join('')
  const cores = ['bg-rose-100 text-rose-700', 'bg-amber-100 text-amber-800', 'bg-emerald-100 text-emerald-700', 'bg-sky-100 text-sky-700', 'bg-violet-100 text-violet-700', 'bg-teal-100 text-teal-700']
  const hash = [...nome].reduce((a, c) => a + c.charCodeAt(0), 0)
  return (
    <span className={cx('inline-flex size-9 shrink-0 items-center justify-center rounded-full text-xs font-bold', cores[hash % cores.length], className)} aria-hidden="true">
      {iniciais || '?'}
    </span>
  )
}
