import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Plus, Wallet } from 'lucide-react'
import { api } from '@/api/client'
import type { Vale } from '@/api/types'
import { Button, Card, EmptyState, ErrorBox, Field, Input, PageHeader, Sheet, Spinner, StatusBadge, Textarea } from '@/components/ui'
import { useToast } from '@/components/toast'
import { addDays, formatBRL, formatData, hojeISO } from '@/lib/format'

export function MeusValesPage() {
  const qc = useQueryClient()
  const toast = useToast()
  const [aberto, setAberto] = useState(false)
  const [valor, setValor] = useState('')
  const [obs, setObs] = useState('')
  const fim = hojeISO()
  const inicio = addDays(fim, -90)
  const q = useQuery({ queryKey: ['motoboy', 'vales'], queryFn: () => api.get<Vale[]>('/motoboy/vales', { inicio, fim }) })

  const pedir = useMutation({
    mutationFn: () => api.post<Vale>('/vales', { valor: Number(valor.replace(',', '.')), observacao: obs || null }),
    onSuccess: () => {
      toast.ok('Vale solicitado. O gerente vai aprovar.')
      setAberto(false)
      setValor('')
      setObs('')
      qc.invalidateQueries({ queryKey: ['motoboy', 'vales'] })
    },
  })

  return (
    <div className="mx-auto max-w-xl">
      <PageHeader title="Meus vales" subtitle="Últimos 90 dias" actions={<Button icon={<Plus className="size-4" />} onClick={() => setAberto(true)}>Pedir vale</Button>} />
      {q.isPending ? <Spinner /> : q.error ? <ErrorBox error={q.error} /> : q.data.length === 0 ? (
        <EmptyState icon={<Wallet className="size-8" />} title="Nenhum vale por aqui" />
      ) : (
        <Card className="divide-y divide-stone-100 p-0 sm:p-0">
          {q.data.map((v) => (
            <div key={v.id} className="flex items-center justify-between gap-3 px-4 py-3">
              <div className="min-w-0">
                <p className="font-semibold">{formatBRL(v.valor)}</p>
                <p className="truncate text-xs text-stone-500">{formatData(v.data)}{v.observacao ? ` · ${v.observacao}` : ''}</p>
              </div>
              <StatusBadge status={v.status} />
            </div>
          ))}
        </Card>
      )}

      <Sheet open={aberto} onClose={() => setAberto(false)} title="Pedir vale"
        footer={<Button className="flex-1" size="lg" loading={pedir.isPending} disabled={!valor} onClick={() => pedir.mutate()}>Enviar pedido</Button>}>
        <div className="flex flex-col gap-4">
          <Field label="Valor (R$)">
            <Input inputMode="decimal" placeholder="0,00" value={valor} onChange={(e) => setValor(e.target.value)} autoFocus />
          </Field>
          <Field label="Motivo">
            <Textarea value={obs} onChange={(e) => setObs(e.target.value)} maxLength={500} placeholder="Ex.: gasolina" />
          </Field>
          <ErrorBox error={pedir.error} />
        </div>
      </Sheet>
    </div>
  )
}
