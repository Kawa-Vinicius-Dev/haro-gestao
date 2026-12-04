import { useEffect, useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { Moon, Package, Sun, Sunset } from 'lucide-react'
import { api } from '@/api/client'
import { useConfigPagamento } from '@/api/hooks'
import type { ConfiguracaoPagamento } from '@/api/types'
import { useToast } from '@/components/toast'
import { MoneyInput } from '@/components/inputs'
import { Button, Card, ErrorBox, Field, PageHeader, Skeleton } from '@/components/ui'
import { formatBRL } from '@/lib/format'

const CAMPOS: { campo: keyof ConfiguracaoPagamento; rotulo: string; icon: React.ReactNode }[] = [
  { campo: 'valorManha', rotulo: 'Turno da manhã', icon: <Sun className="size-4" /> },
  { campo: 'valorTarde', rotulo: 'Intermédio', icon: <Sunset className="size-4" /> },
  { campo: 'valorNoite', rotulo: 'Turno da noite', icon: <Moon className="size-4" /> },
  { campo: 'valorPorEntrega', rotulo: 'Por entrega', icon: <Package className="size-4" /> },
]

type Form = Record<keyof ConfiguracaoPagamento, number | null>

export function ValoresPage() {
  const qc = useQueryClient()
  const toast = useToast()
  const q = useConfigPagamento()
  const [form, setForm] = useState<Form | null>(null)
  useEffect(() => {
    if (q.data) setForm({ ...q.data })
  }, [q.data])
  const salvar = useMutation({
    mutationFn: () => api.put('/configuracao-pagamento', Object.fromEntries(CAMPOS.map(({ campo }) => [campo, form?.[campo] ?? 0]))),
    onSuccess: () => { toast.ok('Valores atualizados'); qc.invalidateQueries({ queryKey: ['config-pagamento'] }) },
  })
  const mudou = q.data && form && CAMPOS.some(({ campo }) => (form[campo] ?? 0) !== q.data[campo])
  const exemplo = form ? (form.valorManha ?? 0) + (form.valorNoite ?? 0) + 20 * (form.valorPorEntrega ?? 0) : 0

  return (
    <div className="mx-auto max-w-lg">
      <PageHeader title="Valores dos motoboys" subtitle="Os novos valores valem para os próximos registros. Dias já lançados mantêm o valor da época." />
      <Card className="flex flex-col gap-4">
        {!form ? (
          <div className="grid grid-cols-2 gap-3">{CAMPOS.map((c) => <Skeleton key={c.campo} className="h-16" />)}</div>
        ) : (
          <div className="grid grid-cols-2 gap-3">
            {CAMPOS.map(({ campo, rotulo, icon }) => (
              <Field key={campo} label={<span className="inline-flex items-center gap-1.5">{icon}{rotulo}</span>}>
                <MoneyInput value={form[campo]} onChange={(v) => setForm((f) => (f ? { ...f, [campo]: v } : f))} />
              </Field>
            ))}
          </div>
        )}
        {form && (
          <p className="rounded-xl bg-stone-50 px-3 py-2 text-xs text-stone-600">
            Exemplo: manhã + noite com 20 entregas = <b className="tabular-nums">{formatBRL(exemplo)}</b>
          </p>
        )}
        <ErrorBox error={salvar.error ?? q.error} />
        <Button size="lg" loading={salvar.isPending} disabled={!mudou} onClick={() => salvar.mutate()}>Salvar valores</Button>
      </Card>
    </div>
  )
}
