import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Check, Pencil, Plus, Trash2, X } from 'lucide-react'
import { api } from '@/api/client'
import { invalidarOperacional, useDecisao, useMotoboys } from '@/api/hooks'
import type { Vale } from '@/api/types'
import { SemanaNav } from '@/components/SemanaNav'
import { useToast } from '@/components/toast'
import { Button, Card, EmptyState, ErrorBox, Field, Input, PageHeader, Select, Sheet, Spinner, StatusBadge, Textarea } from '@/components/ui'
import { addDays, formatBRL, formatDataCurta, hojeISO, inicioSemanaPagamento } from '@/lib/format'

export function ValesPage() {
  const qc = useQueryClient()
  const toast = useToast()
  const [inicio, setInicio] = useState(() => inicioSemanaPagamento(hojeISO()))
  const [form, setForm] = useState<{ aberto: boolean; vale?: Vale }>({ aberto: false })
  const q = useQuery({ queryKey: ['vales', inicio], queryFn: () => api.get<Vale[]>('/vales', { inicio, fim: addDays(inicio, 6) }) })
  const decidir = useDecisao('vales')
  const excluir = useMutation({
    mutationFn: (id: number) => api.delete(`/vales/${id}`),
    onSuccess: () => { toast.ok('Vale excluído'); invalidarOperacional(qc) },
    onError: toast.erro,
  })

  const total = q.data?.filter((v) => v.status === 'APROVADO').reduce((s, v) => s + v.valor, 0) ?? 0

  return (
    <div>
      <PageHeader title="Vales" subtitle={`Aprovados na semana: ${formatBRL(total)} (não são descontados da folha)`}
        actions={<Button icon={<Plus className="size-4" />} onClick={() => setForm({ aberto: true })}>Lançar vale</Button>} />
      <div className="mb-4"><SemanaNav inicio={inicio} onChange={setInicio} /></div>
      {q.isPending ? <Spinner /> : q.error ? <ErrorBox error={q.error} /> : q.data.length === 0 ? <EmptyState title="Nenhum vale nesta semana" /> : (
        <Card className="divide-y divide-stone-100 p-0 sm:p-0">
          {q.data.map((v) => (
            <div key={v.id} className="flex items-center gap-3 px-4 py-3">
              <div className="min-w-0 flex-1">
                <p className="font-medium">{v.motoboyNome} · {formatBRL(v.valor)}</p>
                <p className="truncate text-xs text-stone-500">{formatDataCurta(v.data)}{v.observacao ? ` · ${v.observacao}` : ''}</p>
              </div>
              <StatusBadge status={v.status} />
              <div className="flex shrink-0">
                {v.status === 'PENDENTE' && <>
                  <button className="rounded-lg p-2 text-emerald-600 hover:bg-emerald-50" aria-label="Aprovar" onClick={() => decidir.mutate({ id: v.id, status: 'APROVADO' })}><Check className="size-4" /></button>
                  <button className="rounded-lg p-2 text-red-600 hover:bg-red-50" aria-label="Rejeitar" onClick={() => decidir.mutate({ id: v.id, status: 'REJEITADO' })}><X className="size-4" /></button>
                </>}
                <button className="rounded-lg p-2 text-stone-500 hover:bg-stone-100" aria-label="Editar" onClick={() => setForm({ aberto: true, vale: v })}><Pencil className="size-4" /></button>
                <button className="rounded-lg p-2 text-red-600 hover:bg-red-50" aria-label="Excluir"
                  onClick={() => window.confirm(`Excluir o vale de ${v.motoboyNome}?`) && excluir.mutate(v.id)}><Trash2 className="size-4" /></button>
              </div>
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
  const [valor, setValor] = useState(vale ? String(vale.valor).replace('.', ',') : '')
  const [obs, setObs] = useState(vale?.observacao ?? '')
  const salvar = useMutation({
    mutationFn: () => {
      const body = { motoboyId: Number(motoboyId), data, valor: Number(valor.replace(',', '.')), observacao: obs || null }
      return vale ? api.put<Vale>(`/vales/${vale.id}`, body) : api.post<Vale>('/vales', body)
    },
    onSuccess: () => { toast.ok('Vale salvo'); invalidarOperacional(qc); onClose() },
  })
  return (
    <Sheet open onClose={onClose} title={vale ? 'Editar vale' : 'Lançar vale'}
      footer={<Button className="flex-1" size="lg" loading={salvar.isPending} disabled={!valor || !motoboyId} onClick={() => salvar.mutate()}>Salvar</Button>}>
      <div className="flex flex-col gap-4">
        <Field label="Motoboy">
          <Select value={motoboyId} disabled={!!vale} onChange={(e) => setMotoboyId(e.target.value)}>
            <option value="">Selecione…</option>
            {motoboys.data?.map((m) => <option key={m.id} value={m.id}>{m.nome}</option>)}
          </Select>
        </Field>
        <div className="grid grid-cols-2 gap-3">
          <Field label="Data"><Input type="date" value={data} onChange={(e) => setData(e.target.value)} /></Field>
          <Field label="Valor (R$)"><Input inputMode="decimal" value={valor} onChange={(e) => setValor(e.target.value)} /></Field>
        </div>
        <Field label="Observação"><Textarea value={obs} onChange={(e) => setObs(e.target.value)} maxLength={500} placeholder="Ex.: gasolina, adiantamento" /></Field>
        <ErrorBox error={salvar.error} />
      </div>
    </Sheet>
  )
}
