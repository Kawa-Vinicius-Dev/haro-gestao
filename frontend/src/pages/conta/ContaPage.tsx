import { useState } from 'react'
import { useMutation } from '@tanstack/react-query'
import { KeyRound, LogOut, Mail, Phone, ShieldCheck } from 'lucide-react'
import { api } from '@/api/client'
import type { LoginResponse, Papel } from '@/api/types'
import { useAuth } from '@/auth/AuthContext'
import { useToast } from '@/components/toast'
import { useConfirm } from '@/components/confirm'
import { PasswordInput } from '@/components/inputs'
import { Avatar, Button, Card, CardHeader, ErrorBox, Field, PageHeader } from '@/components/ui'
import { mascararTelefone } from '@/lib/mask'

const ROTULO: Record<Papel, string> = { SUPER_ADMIN: 'Super admin', DONO: 'Dono', GESTOR: 'Gerente', MOTOBOY: 'Motoboy' }

export function ContaPage() {
  const { usuario, sair } = useAuth()
  const confirmar = useConfirm()
  if (!usuario) return null
  return (
    <div className="mx-auto flex max-w-lg flex-col gap-4">
      <PageHeader title="Minha conta" />
      <Card className="flex items-center gap-4">
        <Avatar nome={usuario.nome} className="size-14 text-base" />
        <div className="min-w-0">
          <p className="truncate text-lg font-semibold">{usuario.nome}</p>
          <p className="text-sm text-stone-500">{ROTULO[usuario.papel]}{usuario.empresaNome && ` · ${usuario.empresaNome}`}</p>
        </div>
      </Card>
      <Card padded={false} className="divide-y divide-stone-100 text-sm">
        <Linha icon={<Mail className="size-4" />} rotulo="E-mail" valor={usuario.email} />
        <Linha icon={<Phone className="size-4" />} rotulo="WhatsApp" valor={usuario.telefone ? mascararTelefone(usuario.telefone) : 'Não informado'} />
      </Card>
      <p className="-mt-2 px-1 text-xs text-stone-500">Para mudar nome ou telefone, fale com o seu gerente.</p>
      <TrocarSenha />
      <Button variant="secondary" size="lg" icon={<LogOut className="size-4" />}
        onClick={async () => { if (await confirmar({ titulo: 'Sair do Haro Gestão?', confirmar: 'Sair' })) sair() }}>
        Sair da conta
      </Button>
    </div>
  )
}

function Linha({ icon, rotulo, valor }: { icon: React.ReactNode; rotulo: string; valor: string }) {
  return (
    <div className="flex items-center gap-3 px-4 py-3">
      <span className="text-stone-400">{icon}</span>
      <span className="w-20 text-stone-500">{rotulo}</span>
      <span className="min-w-0 flex-1 truncate text-right font-medium">{valor}</span>
    </div>
  )
}

function TrocarSenha() {
  const { renovarSessao } = useAuth()
  const toast = useToast()
  const [atual, setAtual] = useState('')
  const [nova, setNova] = useState('')
  const [confirmacao, setConfirmacao] = useState('')
  const [tentou, setTentou] = useState(false)
  const erros = {
    atual: atual === '' && 'Informe a senha atual',
    nova: nova.length < 6 ? 'Mínimo de 6 caracteres' : nova === atual && 'Use uma senha diferente da atual',
    confirmacao: confirmacao !== nova && 'As senhas não conferem',
  }
  const salvar = useMutation({
    mutationFn: () => api.patch<LoginResponse>('/usuarios/me/senha', { senhaAtual: atual, novaSenha: nova }),
    onSuccess: (r) => {
      renovarSessao(r)
      toast.ok('Senha alterada. Outros aparelhos foram desconectados.')
      setAtual(''); setNova(''); setConfirmacao(''); setTentou(false)
    },
  })
  function enviar() {
    setTentou(true)
    if (!Object.values(erros).some(Boolean)) salvar.mutate()
  }
  return (
    <Card>
      <CardHeader title="Trocar senha" subtitle="Ao trocar, os outros aparelhos conectados saem da conta." icon={<KeyRound className="size-4" />} />
      <form className="flex flex-col gap-3" onSubmit={(e) => { e.preventDefault(); enviar() }} noValidate>
        <Field label="Senha atual" error={tentou && erros.atual}><PasswordInput value={atual} onChange={(e) => setAtual(e.target.value)} autoComplete="current-password" /></Field>
        <Field label="Nova senha" error={tentou && erros.nova}><PasswordInput value={nova} onChange={(e) => setNova(e.target.value)} autoComplete="new-password" /></Field>
        <Field label="Repita a nova senha" error={tentou && erros.confirmacao}><PasswordInput value={confirmacao} onChange={(e) => setConfirmacao(e.target.value)} autoComplete="new-password" /></Field>
        <ErrorBox error={salvar.error} />
        <Button type="submit" loading={salvar.isPending} icon={<ShieldCheck className="size-4" />}>Salvar nova senha</Button>
      </form>
    </Card>
  )
}
