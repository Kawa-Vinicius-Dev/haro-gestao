import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router'
import { useAuth } from '@/auth/AuthContext'
import { PasswordInput } from '@/components/inputs'
import { Button, ErrorBox, Field, Input } from '@/components/ui'

export function LoginPage() {
  const { entrar } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')
  const [erro, setErro] = useState<unknown>(null)
  const [enviando, setEnviando] = useState(false)

  async function onSubmit(e: FormEvent) {
    e.preventDefault()
    setErro(null)
    setEnviando(true)
    try {
      await entrar(email.trim(), senha)
      navigate('/', { replace: true })
    } catch (err) {
      setErro(err)
      setSenha('')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div className="relative flex min-h-dvh flex-col items-center justify-center overflow-hidden bg-stone-950 px-4 py-10">
      {/* Fundo: brilho da marca sobre o escuro, discreto. */}
      <div className="pointer-events-none absolute -top-40 left-1/2 size-[36rem] -translate-x-1/2 rounded-full bg-brand-400/25 blur-3xl" aria-hidden="true" />
      <div className="relative w-full max-w-sm">
        <div className="mb-8 flex flex-col items-center gap-4 text-center">
          <img src="/logo.png" alt="Haro Sushi" width={64} height={64} className="size-20 rounded-3xl shadow-lg shadow-brand-900/40" />
          <div>
            <h1 className="text-2xl font-bold tracking-tight text-white">Haro Gestão</h1>
            <p className="mt-1 text-sm text-stone-400">Turnos, estoque e financeiro da sua loja</p>
          </div>
        </div>
        <form onSubmit={onSubmit} className="flex flex-col gap-4 rounded-3xl bg-white p-6 shadow-2xl sm:p-7" noValidate>
          <Field label="E-mail">
            <Input type="email" autoComplete="username" inputMode="email" autoCapitalize="none" required value={email}
              onChange={(e) => setEmail(e.target.value)} placeholder="voce@exemplo.com" autoFocus />
          </Field>
          <Field label="Senha">
            <PasswordInput autoComplete="current-password" required value={senha} onChange={(e) => setSenha(e.target.value)} />
          </Field>
          <ErrorBox error={erro} />
          <Button type="submit" size="lg" loading={enviando} disabled={!email || !senha}>Entrar</Button>
          <p className="text-center text-xs text-stone-500">Esqueceu a senha? Peça ao seu gerente para redefinir.</p>
        </form>
      </div>
    </div>
  )
}
