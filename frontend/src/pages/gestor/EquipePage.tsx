import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { KeyRound, MessageCircle, Pencil, Plus, Search, Users } from 'lucide-react'
import { api } from '@/api/client'
import type { Papel, Usuario } from '@/api/types'
import { useAuth } from '@/auth/AuthContext'
import { useToast } from '@/components/toast'
import { PasswordInput, PhoneInput } from '@/components/inputs'
import { Avatar, Badge, Button, Card, EmptyState, ErrorBox, Field, IconButton, Input, ListSkeleton, PageHeader, Segmented, Sheet, Switch } from '@/components/ui'
import { linkWhatsApp, mascararTelefone, soDigitos, telefoneValido } from '@/lib/mask'

const ROTULO: Record<Papel, string> = { SUPER_ADMIN: 'Super admin', DONO: 'Dono', GESTOR: 'Gerente', MOTOBOY: 'Motoboy' }
const COR: Record<Papel, string> = {
  SUPER_ADMIN: 'bg-stone-100 text-stone-700 ring-stone-200',
  DONO: 'bg-violet-50 text-violet-700 ring-violet-200',
  GESTOR: 'bg-sky-50 text-sky-700 ring-sky-200',
  MOTOBOY: 'bg-amber-50 text-amber-800 ring-amber-200',
}
const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

const invalidarEquipe = (qc: ReturnType<typeof useQueryClient>) => {
  qc.invalidateQueries({ queryKey: ['usuarios'] })
  qc.invalidateQueries({ queryKey: ['motoboys'] })
}

export function EquipePage() {
  const { usuario } = useAuth()
  const [novo, setNovo] = useState(false)
  const [editando, setEditando] = useState<Usuario | null>(null)
  const [senhaDe, setSenhaDe] = useState<Usuario | null>(null)
  const [busca, setBusca] = useState('')
  const [mostrar, setMostrar] = useState<'ativos' | 'inativos'>('ativos')
  const q = useQuery({ queryKey: ['usuarios'], queryFn: () => api.get<Usuario[]>('/usuarios') })
  const podeGerenciar = (p: Papel) => p === 'MOTOBOY' || (p === 'GESTOR' && usuario?.papel === 'DONO')

  const lista = (q.data ?? []).filter((u) =>
    (mostrar === 'ativos' ? u.ativo : !u.ativo) &&
    (u.nome.toLowerCase().includes(busca.toLowerCase()) || u.email.toLowerCase().includes(busca.toLowerCase())))
  const inativos = q.data?.filter((u) => !u.ativo).length ?? 0

  return (
    <div className="mx-auto max-w-3xl">
      <PageHeader title="Equipe" subtitle="Quem acessa o sistema e com qual função."
        actions={<Button icon={<Plus className="size-4" />} onClick={() => setNovo(true)}>Novo usuário</Button>} />
      <div className="mb-3 flex flex-wrap items-center gap-2">
        <div className="relative min-w-48 flex-1">
          <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-stone-400" />
          <Input className="pl-9" type="search" placeholder="Buscar por nome ou e-mail" value={busca} onChange={(e) => setBusca(e.target.value)} />
        </div>
        {inativos > 0 && (
          <Segmented size="sm" value={mostrar} onChange={setMostrar} options={[{ value: 'ativos', label: 'Ativos' }, { value: 'inativos', label: `Inativos (${inativos})` }]} />
        )}
      </div>
      {q.isPending ? <ListSkeleton rows={5} /> : q.error ? <ErrorBox error={q.error} onRetry={() => q.refetch()} /> : lista.length === 0 ? (
        <EmptyState icon={<Users className="size-6" />} title="Ninguém encontrado" />
      ) : (
        <Card padded={false} className="divide-y divide-stone-100">
          {lista.map((u) => (
            <div key={u.id} className="flex items-center gap-3 px-4 py-3">
              <Avatar nome={u.nome} className={u.ativo ? undefined : 'opacity-50'} />
              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-2">
                  <p className={u.ativo ? 'truncate font-medium' : 'truncate font-medium text-stone-400'}>{u.nome}</p>
                  <Badge className={COR[u.papel]}>{ROTULO[u.papel]}</Badge>
                </div>
                <p className="truncate text-xs text-stone-500">
                  {u.email}{u.telefone && ` · ${mascararTelefone(u.telefone)}`}
                </p>
              </div>
              <div className="flex shrink-0">
                {u.telefone && (
                  <a href={linkWhatsApp(u.telefone)} target="_blank" rel="noreferrer" aria-label={`WhatsApp de ${u.nome}`} title="Abrir no WhatsApp"
                    className="inline-flex size-9 items-center justify-center rounded-lg text-emerald-600 hover:bg-emerald-50">
                    <MessageCircle className="size-4" />
                  </a>
                )}
                {podeGerenciar(u.papel) && (
                  <>
                    <IconButton label="Redefinir senha" onClick={() => setSenhaDe(u)}><KeyRound className="size-4" /></IconButton>
                    <IconButton label="Editar" onClick={() => setEditando(u)}><Pencil className="size-4" /></IconButton>
                  </>
                )}
              </div>
            </div>
          ))}
        </Card>
      )}
      {novo && <NovoUsuario papeis={usuario?.papel === 'DONO' ? ['MOTOBOY', 'GESTOR'] : ['MOTOBOY']} onClose={() => setNovo(false)} />}
      {editando && <EditarUsuario usuario={editando} onClose={() => setEditando(null)} />}
      {senhaDe && <RedefinirSenha usuario={senhaDe} onClose={() => setSenhaDe(null)} />}
    </div>
  )
}

function NovoUsuario({ papeis, onClose }: { papeis: Papel[]; onClose: () => void }) {
  const qc = useQueryClient()
  const toast = useToast()
  const [nome, setNome] = useState('')
  const [email, setEmail] = useState('')
  const [telefone, setTelefone] = useState('')
  const [senha, setSenha] = useState('')
  const [papel, setPapel] = useState<Papel>(papeis[0])
  const [tentou, setTentou] = useState(false)
  const erros = {
    nome: nome.trim().length < 2 && 'Informe o nome',
    email: !EMAIL_RE.test(email.trim()) && 'E-mail inválido',
    telefone: !telefoneValido(telefone) && 'Telefone incompleto',
    senha: senha.length < 6 && 'Mínimo de 6 caracteres',
  }
  const valido = !Object.values(erros).some(Boolean)
  const criar = useMutation({
    mutationFn: () => api.post('/usuarios', { nome: nome.trim(), email: email.trim(), telefone: soDigitos(telefone) || null, senha, papel }),
    onSuccess: () => { toast.ok(`${nome.split(' ')[0]} foi adicionado à equipe`); invalidarEquipe(qc); onClose() },
  })
  function enviar() {
    setTentou(true)
    if (valido) criar.mutate()
  }
  return (
    <Sheet open onClose={onClose} title="Novo usuário" description="Passe o e-mail e a senha inicial para a pessoa entrar."
      footer={<Button className="flex-1" size="lg" loading={criar.isPending} onClick={enviar}>Criar usuário</Button>}>
      <form className="flex flex-col gap-4" onSubmit={(e) => { e.preventDefault(); enviar() }} noValidate>
        {papeis.length > 1 && (
          <Field label="Função">
            <Segmented full value={papel} onChange={setPapel} options={papeis.map((p) => ({ value: p, label: ROTULO[p] }))} />
          </Field>
        )}
        <Field label="Nome" required error={tentou && erros.nome}><Input value={nome} onChange={(e) => setNome(e.target.value)} autoComplete="off" autoCapitalize="words" maxLength={120} autoFocus /></Field>
        <Field label="E-mail" required error={tentou && erros.email}><Input type="email" inputMode="email" autoComplete="off" autoCapitalize="none" value={email} onChange={(e) => setEmail(e.target.value)} maxLength={160} /></Field>
        <Field label="WhatsApp" hint="Opcional. Vira um atalho para falar com a pessoa." error={tentou && erros.telefone}><PhoneInput value={telefone} onChange={setTelefone} /></Field>
        <Field label="Senha inicial" required error={tentou && erros.senha} hint="Mínimo de 6 caracteres. A pessoa pode trocar depois em Minha conta.">
          <PasswordInput value={senha} onChange={(e) => setSenha(e.target.value)} autoComplete="new-password" />
        </Field>
        <ErrorBox error={criar.error} />
      </form>
    </Sheet>
  )
}

function EditarUsuario({ usuario, onClose }: { usuario: Usuario; onClose: () => void }) {
  const qc = useQueryClient()
  const toast = useToast()
  const [nome, setNome] = useState(usuario.nome)
  const [telefone, setTelefone] = useState(mascararTelefone(usuario.telefone ?? ''))
  const [ativo, setAtivo] = useState(usuario.ativo)
  const erroTel = !telefoneValido(telefone) && 'Telefone incompleto'
  const salvar = useMutation({
    mutationFn: () => api.put(`/usuarios/${usuario.id}`, { nome: nome.trim(), telefone: soDigitos(telefone) || null, ativo }),
    onSuccess: () => { toast.ok('Dados atualizados'); invalidarEquipe(qc); onClose() },
  })
  return (
    <Sheet open onClose={onClose} title={`Editar ${usuario.nome.split(' ')[0]}`} description={usuario.email}
      footer={<Button className="flex-1" size="lg" loading={salvar.isPending} disabled={nome.trim().length < 2 || Boolean(erroTel)} onClick={() => salvar.mutate()}>Salvar</Button>}>
      <div className="flex flex-col gap-4">
        <Field label="Nome" required><Input value={nome} onChange={(e) => setNome(e.target.value)} maxLength={120} /></Field>
        <Field label="WhatsApp" error={erroTel}><PhoneInput value={telefone} onChange={setTelefone} /></Field>
        <div className="rounded-xl bg-stone-50 px-3 py-2 ring-1 ring-stone-200/70">
          <Switch checked={ativo} onChange={setAtivo} label="Acesso ativo"
            description={ativo ? 'Pode entrar no sistema.' : 'Não consegue entrar e é desconectado na hora. O histórico é mantido.'} />
        </div>
        <ErrorBox error={salvar.error} />
      </div>
    </Sheet>
  )
}

function RedefinirSenha({ usuario, onClose }: { usuario: Usuario; onClose: () => void }) {
  const toast = useToast()
  const [senha, setSenha] = useState('')
  const salvar = useMutation({
    mutationFn: () => api.patch(`/usuarios/${usuario.id}/senha`, { novaSenha: senha }),
    onSuccess: () => { toast.ok('Senha redefinida. A pessoa precisa entrar de novo.'); onClose() },
  })
  return (
    <Sheet open onClose={onClose} title={`Nova senha de ${usuario.nome.split(' ')[0]}`} description="As sessões abertas dessa pessoa serão encerradas."
      footer={<Button className="flex-1" size="lg" loading={salvar.isPending} disabled={senha.length < 6} onClick={() => salvar.mutate()}>Redefinir senha</Button>}>
      <Field label="Nova senha" hint="Mínimo de 6 caracteres."><PasswordInput value={senha} onChange={(e) => setSenha(e.target.value)} autoComplete="new-password" autoFocus /></Field>
      <div className="mt-3"><ErrorBox error={salvar.error} /></div>
    </Sheet>
  )
}
