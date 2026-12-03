import { useEffect, useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { api } from '@/api/client'
import { useConfigPagamento } from '@/api/hooks'
import type { ConfiguracaoPagamento } from '@/api/types'
import { useToast } from '@/components/toast'
import { Button, Card, ErrorBox, Field, Input, PageHeader, Spinner } from '@/components/ui'

const CAMPOS: { campo: keyof ConfiguracaoPagamento; rotulo: string }[] = [
  { campo: 'valorManha', rotulo: 'Turno da manhã' },
  { campo: 'valorTarde', rotulo: 'Intermédio' },
  { campo: 'valorNoite', rotulo: 'Turno da noite' },
  { campo: 'valorPorEntrega', rotulo: 'Por entrega' },
]

export function ValoresPage() {
  const qc = useQueryClient()
  const toast = useToast()
  const q = useConfigPagamento()
  const [form, setForm] = useState<Record<string, string>>({})
  useEffect(() => {
    if (q.data) setForm(Object.fromEntries(CAMPOS.map(({ campo }) => [campo, String(q.data[campo]).replace('.', ',')])))
  }, [q.data])
  const salvar = useMutation({
    mutationFn: () => api.put('/configuracao-pagamento', Object.fromEntries(CAMPOS.map(({ campo }) => [campo, Number((form[campo] ?? '0').replace(',', '.'))]))),
    onSuccess: () => { toast.ok('Valores atualizados'); qc.invalidateQueries({ queryKey: ['config-pagamento'] }) },
  })
  if (q.isPending) return <Spinner />
  return (
    <div className="mx-auto max-w-lg">
      <PageHeader title="Valores dos motoboys" subtitle="Novos valores valem para os próximos registros. Dias já lançados mantêm o valor da época." />
      <Card className="flex flex-col gap-4">
        <div className="grid grid-cols-2 gap-3">
          {CAMPOS.map(({ campo, rotulo }) => (
            <Field key={campo} label={`${rotulo} (R$)`}>
              <Input inputMode="decimal" value={form[campo] ?? ''} onChange={(e) => setForm((f) => ({ ...f, [campo]: e.target.value }))} />
            </Field>
          ))}
        </div>
        <ErrorBox error={salvar.error ?? q.error} />
        <Button size="lg" loading={salvar.isPending} onClick={() => salvar.mutate()}>Salvar valores</Button>
      </Card>
    </div>
  )
}
