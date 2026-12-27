import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Plus, Wallet } from 'lucide-react'
import { api } from '@/api/client'
import type { Vale } from '@/api/types'
import { Button, Card, EmptyState, ErrorBox, Field, ListSkeleton, PageHeader, Sheet, StatusBadge, Textarea } from '@/components/ui'
import { MoneyInput } from '@/components/inputs'
import { useToast } from '@/components/toast'
import { addDays, formatBRL, formatData, hojeISO } from '@/lib/format'

const SUGESTOES = [20, 50, 100]

export function MeusValesPage() {
  const qc = useQueryClient()
  const toast = useToast()
  const [aberto, setAberto] = useState(false)
  const [valor, setValor] = useState<number | null>(null)
  const [obs, setObs] = useState('')
  const fim = hojeISO()
  const inicio = addDays(fim, -90)
  const q = useQuery({ queryKey: ['motoboy', 'vales'], queryFn: () => api.get<Vale[]>('/motoboy/vales', { inicio, fim }) })

  const pedir = useMutation({
    mutationFn: () => api.post<Vale>('/vales', { valor, observacao: obs.trim() || null }),
    onSuccess: () => {
      toast.ok('Vale solicitado. O gerente vai aprovar.')
      fechar()
      qc.invalidateQueries({ queryKey: ['motoboy', 'vales'] })
    },
  })

  function fechar() {
    setAberto(false)
    setValor(null)
    setObs('')
    pedir.reset()
  }

  const pendentes = q.data?.filter((v) => v.status === 'PENDENTE').reduce((s, v) => s + v.valor, 0) ?? 0

  return (
    <div className="mx-auto max-w-xl">
      <PageHeader title="Meus vales" subtitle="Últimos 90 dias"
        actions={<Button icon={<Plus className="size-4" />} onClick={() => setAberto(true)}>Pedir vale</Button>} />
      {pendentes > 0 && (
        <p className="mb-3 rounded-xl bg-amber-50 px-4 py-2.5 text-sm text-amber-800 ring-1 ring-amber-200">
          {formatBRL(pendentes)} aguardando aprovação do gerente.
        </p>
      )}
      {q.isPending ? <ListSkeleton /> : q.error ? <ErrorBox error={q.error} onRetry={() => q.refetch()} /> : q.data.length === 0 ? (
        <EmptyState icon={<Wallet className="size-6" />} title="Nenhum vale por aqui"
          action={<Button variant="secondary" onClick={() => setAberto(true)}>Pedir um vale</Button>}>
          Precisa de um adiantamento? Peça aqui e o gerente aprova.
        </EmptyState>
      ) : (
        <Card padded={false} className="divide-y divide-stone-100">
          {q.data.map((v) => (
            <div key={v.id} className="flex items-center justify-between gap-3 px-4 py-3.5">
              <div className="min-w-0">
                <p className="font-semibold tabular-nums">{formatBRL(v.valor)}</p>
                <p className="truncate text-xs text-stone-500">{formatData(v.data)}{v.observacao ? ` · ${v.observacao}` : ''}</p>
              </div>
              <StatusBadge status={v.status} />
            </div>
          ))}
        </Card>
      )}

      <Sheet open={aberto} onClose={fechar} title="Pedir vale" description="O valor não é descontado automaticamente da sua semana."
        footer={<Button className="flex-1" size="lg" loading={pedir.isPending} disabled={!valor} onClick={() => pedir.mutate()}>Enviar pedido</Button>}>
        <div className="flex flex-col gap-4">
          <Field label="Valor" required>
            <MoneyInput value={valor} onChange={setValor} inputClassName="text-xl font-semibold h-14" autoFocus />
          </Field>
          <div className="flex gap-2">
            {SUGESTOES.map((s) => (
              <button key={s} type="button" onClick={() => setValor(s)}
                className="flex-1 rounded-xl py-2 text-sm font-semibold text-stone-700 ring-1 ring-stone-200 hover:bg-stone-50 aria-pressed:bg-brand-50 aria-pressed:text-brand-700 aria-pressed:ring-brand-200"
                aria-pressed={valor === s}>
                {formatBRL(s)}
              </button>
            ))}
          </div>
          <Field label="Motivo" hint="Opcional, ajuda o gerente a aprovar mais rápido.">
            <Textarea value={obs} onChange={(e) => setObs(e.target.value)} maxLength={500} placeholder="Ex.: gasolina" />
          </Field>
          <ErrorBox error={pedir.error} />
        </div>
      </Sheet>
    </div>
  )
}
