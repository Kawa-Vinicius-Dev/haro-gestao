import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Building2, Plus } from 'lucide-react'
import { api } from '@/api/client'
import type { Empresa } from '@/api/types'
import { useToast } from '@/components/toast'
import { Badge, Button, Card, EmptyState, ErrorBox, Field, Input, PageHeader, Sheet, Spinner } from '@/components/ui'
import { formatDataHora } from '@/lib/format'

export function EmpresasPage() {
  const qc = useQueryClient()
  const toast = useToast()
  const [novo, setNovo] = useState(false)
  const q = useQuery({ queryKey: ['empresas'], queryFn: () => api.get<Empresa[]>('/admin/empresas') })
  const alternar = useMutation({
    mutationFn: (e: Empresa) => api.put(`/admin/empresas/${e.id}`, { nome: e.nome, ativa: !e.ativa }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['empresas'] }),
    onError: toast.erro,
  })
  return (
    <div className="mx-auto max-w-3xl">
      <PageHeader title="Empresas clientes" subtitle="Cada empresa tem seus dados isolados e um dono responsável."
        actions={<Button icon={<Plus className="size-4" />} onClick={() => setNovo(true)}>Nova empresa</Button>} />
      {q.isPending ? <Spinner /> : q.error ? <ErrorBox error={q.error} /> : q.data.length === 0 ? (
        <EmptyState icon={<Building2 className="size-8" />} title="Nenhuma empresa ainda" />
      ) : (
        <Card className="divide-y divide-stone-100 p-0 sm:p-0">
          {q.data.map((e) => (
            <div key={e.id} className="flex items-center gap-3 px-4 py-3">
              <div className="min-w-0 flex-1">
                <p className="font-medium">{e.nome}</p>
                <p className="text-xs text-stone-500">desde {formatDataHora(e.criadoEm)}</p>
              </div>
              <Badge className={e.ativa ? 'bg-emerald-50 text-emerald-700 ring-emerald-200' : undefined}>{e.ativa ? 'Ativa' : 'Suspensa'}</Badge>
              <Button size="sm" variant={e.ativa ? 'danger' : 'secondary'} onClick={() => alternar.mutate(e)}>{e.ativa ? 'Suspender' : 'Reativar'}</Button>
            </div>
          ))}
        </Card>
      )}
      {novo && <NovaEmpresa onClose={() => setNovo(false)} />}
    </div>
  )
}

function NovaEmpresa({ onClose }: { onClose: () => void }) {
  const qc = useQueryClient()
  const toast = useToast()
  const [f, setF] = useState({ nome: '', donoNome: '', donoEmail: '', donoSenha: '' })
  const set = (k: keyof typeof f) => (e: React.ChangeEvent<HTMLInputElement>) => setF((s) => ({ ...s, [k]: e.target.value }))
  const criar = useMutation({
    mutationFn: () => api.post('/admin/empresas', f),
    onSuccess: () => { toast.ok('Empresa criada'); qc.invalidateQueries({ queryKey: ['empresas'] }); onClose() },
  })
  return (
    <Sheet open onClose={onClose} title="Nova empresa"
      footer={<Button className="flex-1" size="lg" loading={criar.isPending} onClick={() => criar.mutate()}>Criar empresa</Button>}>
      <div className="flex flex-col gap-4">
        <Field label="Nome da empresa"><Input value={f.nome} onChange={set('nome')} autoFocus /></Field>
        <p className="text-sm font-medium text-stone-700">Dono</p>
        <Field label="Nome"><Input value={f.donoNome} onChange={set('donoNome')} /></Field>
        <Field label="E-mail"><Input type="email" value={f.donoEmail} onChange={set('donoEmail')} /></Field>
        <Field label="Senha inicial"><Input value={f.donoSenha} onChange={set('donoSenha')} /></Field>
        <p className="text-xs text-stone-500">A empresa começa com os valores padrão de turno (R$ 60 / 45 / 70 e R$ 1 por entrega), editáveis depois.</p>
        <ErrorBox error={criar.error} />
      </div>
    </Sheet>
  )
}
