import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { KeyRound, Plus, UserCheck, UserX } from 'lucide-react'
import { api } from '@/api/client'
import type { Papel, Usuario } from '@/api/types'
import { useAuth } from '@/auth/AuthContext'
import { useToast } from '@/components/toast'
import { Badge, Button, Card, ErrorBox, Field, Input, PageHeader, Select, Sheet, Spinner } from '@/components/ui'

const ROTULO: Record<Papel, string> = { SUPER_ADMIN: 'Super admin', DONO: 'Dono', GESTOR: 'Gerente', MOTOBOY: 'Motoboy' }

export function EquipePage() {
  const qc = useQueryClient()
  const toast = useToast()
  const { usuario } = useAuth()
  const [novo, setNovo] = useState(false)
  const [senhaDe, setSenhaDe] = useState<Usuario | null>(null)
  const q = useQuery({ queryKey: ['usuarios'], queryFn: () => api.get<Usuario[]>('/usuarios') })
  const alternar = useMutation({
    mutationFn: (u: Usuario) => api.put(`/usuarios/${u.id}`, { nome: u.nome, ativo: !u.ativo }),
    onSuccess: () => { qc.invalidateQueries({ queryKey: ['usuarios'] }); qc.invalidateQueries({ queryKey: ['motoboys'] }) },
    onError: toast.erro,
  })
  const podeGerenciar = (p: Papel) => p === 'MOTOBOY' || (p === 'GESTOR' && usuario?.papel === 'DONO')

  return (
    <div className="mx-auto max-w-3xl">
      <PageHeader title="Equipe" actions={<Button icon={<Plus className="size-4" />} onClick={() => setNovo(true)}>Novo usuário</Button>} />
      {q.isPending ? <Spinner /> : q.error ? <ErrorBox error={q.error} /> : (
        <Card className="divide-y divide-stone-100 p-0 sm:p-0">
          {q.data.map((u) => (
            <div key={u.id} className="flex items-center gap-3 px-4 py-3">
              <div className="min-w-0 flex-1">
                <p className={u.ativo ? 'font-medium' : 'font-medium text-stone-400 line-through'}>{u.nome}</p>
                <p className="truncate text-xs text-stone-500">{u.email}</p>
              </div>
              <Badge>{ROTULO[u.papel]}</Badge>
              {podeGerenciar(u.papel) && (
                <div className="flex">
                  <button className="rounded-lg p-2 text-stone-500 hover:bg-stone-100" aria-label="Trocar senha" onClick={() => setSenhaDe(u)}><KeyRound className="size-4" /></button>
                  <button className="rounded-lg p-2 text-stone-500 hover:bg-stone-100" aria-label={u.ativo ? 'Desativar' : 'Reativar'} onClick={() => alternar.mutate(u)}>
                    {u.ativo ? <UserX className="size-4" /> : <UserCheck className="size-4" />}
                  </button>
                </div>
              )}
            </div>
          ))}
        </Card>
      )}
      {novo && <NovoUsuario papeis={usuario?.papel === 'DONO' ? ['MOTOBOY', 'GESTOR'] : ['MOTOBOY']} onClose={() => setNovo(false)} />}
      {senhaDe && <TrocarSenha usuario={senhaDe} onClose={() => setSenhaDe(null)} />}
    </div>
  )
}

function NovoUsuario({ papeis, onClose }: { papeis: Papel[]; onClose: () => void }) {
  const qc = useQueryClient()
  const toast = useToast()
  const [nome, setNome] = useState('')
  const [email, setEmail] = useState('')
  const [senha, setSenha] = useState('')
  const [papel, setPapel] = useState<Papel>(papeis[0])
  const criar = useMutation({
    mutationFn: () => api.post('/usuarios', { nome, email, senha, papel }),
    onSuccess: () => {
      toast.ok('Usuário criado')
      qc.invalidateQueries({ queryKey: ['usuarios'] })
      qc.invalidateQueries({ queryKey: ['motoboys'] })
      onClose()
    },
  })
  return (
    <Sheet open onClose={onClose} title="Novo usuário"
      footer={<Button className="flex-1" size="lg" loading={criar.isPending} onClick={() => criar.mutate()}>Criar</Button>}>
      <div className="flex flex-col gap-4">
        <Field label="Nome"><Input value={nome} onChange={(e) => setNome(e.target.value)} autoFocus /></Field>
        <Field label="E-mail"><Input type="email" value={email} onChange={(e) => setEmail(e.target.value)} /></Field>
        <Field label="Senha inicial" hint="Mínimo de 6 caracteres. A pessoa pode trocar depois."><Input value={senha} onChange={(e) => setSenha(e.target.value)} /></Field>
        <Field label="Função">
          <Select value={papel} onChange={(e) => setPapel(e.target.value as Papel)}>
            {papeis.map((p) => <option key={p} value={p}>{ROTULO[p]}</option>)}
          </Select>
        </Field>
        <ErrorBox error={criar.error} />
      </div>
    </Sheet>
  )
}

function TrocarSenha({ usuario, onClose }: { usuario: Usuario; onClose: () => void }) {
  const toast = useToast()
  const [senha, setSenha] = useState('')
  const salvar = useMutation({
    mutationFn: () => api.patch(`/usuarios/${usuario.id}/senha`, { novaSenha: senha }),
    onSuccess: () => { toast.ok('Senha alterada'); onClose() },
  })
  return (
    <Sheet open onClose={onClose} title={`Nova senha de ${usuario.nome}`}
      footer={<Button className="flex-1" size="lg" loading={salvar.isPending} disabled={senha.length < 6} onClick={() => salvar.mutate()}>Salvar</Button>}>
      <Field label="Nova senha"><Input value={senha} onChange={(e) => setSenha(e.target.value)} autoFocus /></Field>
      <div className="mt-3"><ErrorBox error={salvar.error} /></div>
    </Sheet>
  )
}
