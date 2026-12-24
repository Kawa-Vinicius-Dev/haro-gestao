import { forwardRef, useState, type InputHTMLAttributes } from 'react'
import { Eye, EyeOff } from 'lucide-react'
import { formatarMoeda, mascararDecimal, mascararInteiro, mascararTelefone, parseMoeda } from '@/lib/mask'
import { cx, inputBase } from './ui'

type Base = Omit<InputHTMLAttributes<HTMLInputElement>, 'value' | 'onChange' | 'type'>

/** Campo com prefixo/sufixo fixo (R$, kg…) dentro da borda. */
function Afixado({ prefixo, sufixo, className, inputClassName, ...rest }: InputHTMLAttributes<HTMLInputElement> & { prefixo?: string; sufixo?: string; inputClassName?: string }) {
  return (
    <div className={cx('relative', className)}>
      {prefixo && <span className="pointer-events-none absolute top-1/2 left-3.5 -translate-y-1/2 text-sm font-medium text-stone-500">{prefixo}</span>}
      <input
        className={cx(inputBase, 'h-11 tabular-nums', prefixo && 'pl-10', sufixo && 'pr-12', inputClassName)}
        {...rest}
      />
      {sufixo && <span className="pointer-events-none absolute top-1/2 right-3.5 -translate-y-1/2 text-sm text-stone-500">{sufixo}</span>}
    </div>
  )
}

/**
 * Valor em reais com máscara de maquininha: os dígitos entram pela direita (1 → 0,01; 1234 → 12,34).
 * Abre o teclado numérico no celular e nunca aceita texto inválido.
 */
export function MoneyInput({ value, onChange, className, inputClassName, ...rest }: Base & { value: number | null; onChange: (v: number | null) => void; inputClassName?: string }) {
  return (
    <Afixado
      prefixo="R$"
      inputMode="numeric"
      autoComplete="off"
      placeholder="0,00"
      value={formatarMoeda(value)}
      onChange={(e) => {
        const v = parseMoeda(e.target.value)
        onChange(v === 0 ? null : v) // apagar tudo deixa o campo vazio em vez de travar em 0,00
      }}
      className={className}
      inputClassName={cx('text-right', inputClassName)}
      {...rest}
    />
  )
}

/** Quantidade decimal (kg, L, un). Guarda o texto mascarado; converta com `parseDecimal` ao salvar. */
export const DecimalInput = forwardRef<HTMLInputElement, Base & { value: string; onChange: (v: string) => void; unidade?: string; casas?: number; inputClassName?: string }>(
  function DecimalInput({ value, onChange, unidade, casas = 3, className, inputClassName, ...rest }, ref) {
    return (
      <div className={cx('relative', className)}>
        <input
          ref={ref}
          type="text"
          inputMode="decimal"
          autoComplete="off"
          value={value}
          onChange={(e) => onChange(mascararDecimal(e.target.value, casas))}
          className={cx(inputBase, 'h-11 text-right tabular-nums', unidade && 'pr-11', inputClassName)}
          {...rest}
        />
        {unidade && <span className="pointer-events-none absolute top-1/2 right-3 -translate-y-1/2 text-xs font-medium text-stone-400">{unidade}</span>}
      </div>
    )
  },
)

export function IntegerInput({ value, onChange, max, className, ...rest }: Base & { value: number; onChange: (v: number) => void; max?: number }) {
  return (
    <input
      type="text"
      inputMode="numeric"
      pattern="[0-9]*"
      autoComplete="off"
      value={String(value)}
      onFocus={(e) => e.currentTarget.select()}
      onChange={(e) => onChange(Number(mascararInteiro(e.target.value, max) || 0))}
      className={cx(inputBase, 'h-11 text-center tabular-nums', className)}
      {...rest}
    />
  )
}

/** Telefone com DDD: (11) 98888-7777. Guarda o texto mascarado. */
export function PhoneInput({ value, onChange, className, ...rest }: Base & { value: string; onChange: (v: string) => void }) {
  return (
    <input
      type="tel"
      inputMode="tel"
      autoComplete="tel-national"
      placeholder="(11) 98888-7777"
      value={value}
      onChange={(e) => onChange(mascararTelefone(e.target.value))}
      className={cx(inputBase, 'h-11 tabular-nums', className)}
      {...rest}
    />
  )
}

/** Senha com botão de mostrar/ocultar. */
export const PasswordInput = forwardRef<HTMLInputElement, Omit<InputHTMLAttributes<HTMLInputElement>, 'type'>>(function PasswordInput({ className, ...rest }, ref) {
  const [visivel, setVisivel] = useState(false)
  return (
    <div className={cx('relative', className)}>
      <input ref={ref} type={visivel ? 'text' : 'password'} className={cx(inputBase, 'h-11 pr-11')} {...rest} />
      <button
        type="button"
        onClick={() => setVisivel((v) => !v)}
        className="absolute top-1/2 right-1.5 flex size-8 -translate-y-1/2 items-center justify-center rounded-lg text-stone-500 hover:bg-stone-100"
        aria-label={visivel ? 'Ocultar senha' : 'Mostrar senha'}
      >
        {visivel ? <EyeOff className="size-4" /> : <Eye className="size-4" />}
      </button>
    </div>
  )
})
