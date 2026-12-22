import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Check, Pencil, Plus, Trash2, Wallet, X } from 'lucide-react'
import { api } from '@/api/client'
import { invalidarOperacional, useDecisao, useMotoboys, usePodeAlterarVales, useSemanaFechada } from '@/api/hooks'
import { SemanaFechadaAviso } from '@/components/SemanaFechada'
import type { Vale } from '@/api/types'
import { SemanaNav } from '@/components/SemanaNav'
import { useToast } from '@/components/toast'
import { Avatar, Button, Card, EmptyState, ErrorBox, Field, IconButton, Input, ListSkeleton, PageHeader, Select, Sheet, Stat, StatusBadge, Textarea } from '@/components/ui'
import { MoneyInput } from '@/components/inputs'
import { useConfirm } from '@/components/confirm'
import { addDays, formatBRL, formatDataCurta, hojeISO, inicioSemanaPagamento } from '@/lib/format'

export function ValesPage() {
  const qc = useQueryClient()
  const toast = useToast()
  const [inicio, setInicio] = useState(() => inicioSemanaPagamento(hojeISO()))
  const [form, setForm] = useState<{ aberto: boolean; vale?: Vale }>({ aberto: false })
  const q = useQuery({ queryKey: ['vales', inicio], queryFn: () => api.get<Vale[]>('/vales', { inicio, fim: addDays(inicio, 6) }) })
  const decidir = useDecisao('vales')
  const fechada = useSemanaFechada(inicio)
  const podeAlterar = usePodeAlterarVales()
  const editavel = podeAlterar && !fechada
  const excluir = useMutation({
    mutationFn: (id: number) => api.delete(`/vales/${id}`),
    onSuccess: () => { toast.ok('Vale excluído'); invalidarOperacional(qc) },
    onError: toast.erro,
  })

  const confirmar = useConfirm()
  const total = q.data?.filter((v) => v.status === 'APROVADO').reduce((s, v) => s + v.valor, 0) ?? 0
  const pendente = q.data?.filter((v) => v.status === 'PENDENTE').reduce((s, v) => s + v.valor, 0) ?? 0

  async function remover(v: Vale) {
    if (await confirmar({ titulo: 'Excluir vale?', mensagem: `Vale de ${formatBRL(v.valor)} de ${v.motoboyNome} em ${formatDataCurta(v.data)}.`, confirmar: 'Excluir', perigo: true })) {
      excluir.mutate(v.id)
    }
  }

  return (
    <div>
      <PageHeader title="Vales"
        subtitle={podeAlterar ? 'Adiantamentos dos motoboys. Não são descontados automaticamente da folha.' : 'Consulta dos adiantamentos. Quem lança, aprova e corrige vales é o gestor.'}
        actions={podeAlterar && <Button icon={<Plus className="size-4" />} onClick={() => setForm({ aberto: true })}>Lançar vale</Button>} />
      <div className="mb-4"><SemanaNav inicio={inicio} onChange={setInicio} /></div>
      {fechada && <SemanaFechadaAviso fechamento={fechada} />}
      {q.data && q.data.length > 0 && (
        <div className="mb-4 grid grid-cols-2 gap-3">
          <Stat label="Aprovados na semana" value={formatBRL(total)} tone="good" />
          <Stat label="Aguardando aprovação" value={formatBRL(pendente)} tone={pendente ? 'warn' : 'default'} />
        </div>
      )}
      {q.isPending ? <ListSkeleton /> : q.error ? <ErrorBox error={q.error} onRetry={() => q.refetch()} /> : q.data.length === 0 ? (
        <EmptyState icon={<Wallet className="size-6" />} title="Nenhum vale nesta semana" />
      ) : (
        <Card padded={false} className="divide-y divide-stone-100">
          {q.data.map((v) => (
            <div key={v.id} className="flex flex-wrap items-center gap-x-3 gap-y-2 px-4 py-3 sm:flex-nowrap">
              <Avatar nome={v.motoboyNome} />
              <div className="min-w-0 flex-1">
                <p className="truncate font-medium">{v.motoboyNome}</p>
                <p className="truncate text-xs text-stone-500">{formatDataCurta(v.data)}{v.observacao ? ` · ${v.observacao}` : ''}</p>
              </div>
              <div className="text-right">
                <p className="font-semibold tabular-nums">{formatBRL(v.valor)}</p>
                <StatusBadge status={v.status} />
              </div>
              {editavel && <div className="flex w-full shrink-0 justify-end gap-1 sm:w-auto">
                {v.status === 'PENDENTE' && <>
                  <Button size="sm" variant="success" icon={<Check className="size-4" />} onClick={() => decidir.mutate({ id: v.id, status: 'APROVADO' })}>Aprovar</Button>
                  <IconButton label="Rejeitar" tone="danger" onClick={() => decidir.mutate({ id: v.id, status: 'REJEITADO' })}><X className="size-4" /></IconButton>
                </>}
                <IconButton label="Editar" onClick={() => setForm({ aberto: true, vale: v })}><Pencil className="size-4" /></IconButton>
                <IconButton label="Excluir" tone="danger" onClick={() => remover(v)}><Trash2 className="size-4" /></IconButton>
              </div>}
            </div>
          ))}
        </Card>
      )}
      {form.aberto && <ValeForm key={form.vale?.id ?? 'novo'} vale={form.vale} onClose={() => setForm({ aberto: false })} />}
    </div>
  )
}

function ValeForm({ vale, onClose }: { vale?: Vale; onClose: () => void }) {
  const qc = useQueryClient()
  const toast = useToast()
  const motoboys = useMotoboys()
  const [motoboyId, setMotoboyId] = useState(vale ? String(vale.motoboyId) : '')
  const [data, setData] = useState(vale?.data ?? hojeISO())
  const [valor, setValor] = useState<number | null>(vale?.valor ?? null)
  const [obs, setObs] = useState(vale?.observacao ?? '')
  const salvar = useMutation({
    mutationFn: () => {
      const body = { motoboyId: Number(motoboyId), data, valor, observacao: obs.trim() || null }
      return vale ? api.put<Vale>(`/vales/${vale.id}`, body) : api.post<Vale>('/vales', body)
    },
    onSuccess: () => { toast.ok('Vale salvo'); invalidarOperacional(qc); onClose() },
  })
  return (
    <Sheet open onClose={onClose} title={vale ? 'Editar vale' : 'Lançar vale'}
      footer={<Button className="flex-1" size="lg" loading={salvar.isPending} disabled={!valor || !motoboyId} onClick={() => salvar.mutate()}>Salvar</Button>}>
      <div className="flex flex-col gap-4">
        <Field label="Motoboy" required hint={!vale ? 'Lançado por você, o vale já entra aprovado.' : undefined}>
          <Select value={motoboyId} disabled={!!vale} onChange={(e) => setMotoboyId(e.target.value)}>
            <option value="">Selecione…</option>
            {motoboys.data?.map((m) => <option key={m.id} value={m.id}>{m.nome}</option>)}
          </Select>
        </Field>
        <div className="grid grid-cols-2 gap-3">
          <Field label="Data" required><Input type="date" max={hojeISO()} value={data} onChange={(e) => setData(e.target.value)} /></Field>
          <Field label="Valor" required><MoneyInput value={valor} onChange={setValor} /></Field>
        </div>
        <Field label="Observação"><Textarea value={obs} onChange={(e) => setObs(e.target.value)} maxLength={500} placeholder="Ex.: gasolina, adiantamento" /></Field>
        <ErrorBox error={salvar.error} />
      </div>
    </Sheet>
  )
}
