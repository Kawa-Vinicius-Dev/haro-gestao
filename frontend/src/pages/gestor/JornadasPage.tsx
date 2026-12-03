import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Pencil, Plus, Trash2 } from 'lucide-react'
import { api } from '@/api/client'
import { invalidarOperacional } from '@/api/hooks'
import type { Jornada } from '@/api/types'
import { JornadaForm } from '@/components/JornadaForm'
import { SemanaNav } from '@/components/SemanaNav'
import { useToast } from '@/components/toast'
import { Button, Card, EmptyState, ErrorBox, PageHeader, Spinner, StatusBadge } from '@/components/ui'
import { addDays, formatBRL, formatDataCurta, formatDiaSemana, hojeISO, inicioSemanaPagamento, rotuloTurno } from '@/lib/format'

export function JornadasPage() {
  const qc = useQueryClient()
  const toast = useToast()
  const [inicio, setInicio] = useState(() => inicioSemanaPagamento(hojeISO()))
  const [form, setForm] = useState<{ aberto: boolean; jornada?: Jornada }>({ aberto: false })
  const fim = addDays(inicio, 6)
  const q = useQuery({ queryKey: ['jornadas', inicio], queryFn: () => api.get<Jornada[]>('/jornadas', { inicio, fim }) })

  const excluir = useMutation({
    mutationFn: (id: number) => api.delete(`/jornadas/${id}`),
    onSuccess: () => {
      toast.ok('Registro excluído')
      invalidarOperacional(qc)
    },
    onError: toast.erro,
  })

  return (
    <div>
      <PageHeader title="Turnos dos motoboys" subtitle="Lance pelo motoboy que esqueceu e corrija registros."
        actions={<Button icon={<Plus className="size-4" />} onClick={() => setForm({ aberto: true })}>Lançar turno</Button>} />
      <div className="mb-4"><SemanaNav inicio={inicio} onChange={setInicio} /></div>
      {q.isPending ? <Spinner /> : q.error ? <ErrorBox error={q.error} /> : q.data.length === 0 ? (
        <EmptyState title="Nenhum turno nesta semana" />
      ) : (
        <Card className="divide-y divide-stone-100 p-0 sm:p-0">
          {q.data.map((j) => (
            <div key={j.id} className="flex items-center gap-3 px-4 py-3">
              <div className="w-12 shrink-0 text-center">
                <p className="text-xs uppercase text-stone-500">{formatDiaSemana(j.data)}</p>
                <p className="font-semibold">{formatDataCurta(j.data)}</p>
              </div>
              <div className="min-w-0 flex-1">
                <p className="truncate font-medium">{j.motoboyNome}</p>
                <p className="truncate text-xs text-stone-500">{j.turnos.map((t) => rotuloTurno(t.tipo)).join(' + ')} · {j.quantidadeEntregas} entregas</p>
              </div>
              <div className="hidden sm:block"><StatusBadge status={j.status} /></div>
              <p className="w-24 text-right font-semibold tabular-nums">{formatBRL(j.valorTotal)}</p>
              <div className="flex shrink-0">
                <button className="rounded-lg p-2 text-stone-500 hover:bg-stone-100" onClick={() => setForm({ aberto: true, jornada: j })} aria-label="Editar"><Pencil className="size-4" /></button>
                <button className="rounded-lg p-2 text-red-600 hover:bg-red-50" aria-label="Excluir"
                  onClick={() => window.confirm(`Excluir o registro de ${j.motoboyNome} em ${formatDataCurta(j.data)}?`) && excluir.mutate(j.id)}>
                  <Trash2 className="size-4" />
                </button>
              </div>
            </div>
          ))}
        </Card>
      )}
      {form.aberto && <JornadaForm key={form.jornada?.id ?? 'novo'} open jornada={form.jornada} onClose={() => setForm({ aberto: false })} />}
    </div>
  )
}
