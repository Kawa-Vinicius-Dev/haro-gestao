import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CalendarCheck, Check, Pencil, Plus, Trash2, X } from 'lucide-react'
import { api } from '@/api/client'
import { invalidarOperacional } from '@/api/hooks'
import type { Jornada } from '@/api/types'
import { JornadaForm } from '@/components/JornadaForm'
import { SemanaNav } from '@/components/SemanaNav'
import { useToast } from '@/components/toast'
import { Avatar, Button, Card, EmptyState, ErrorBox, IconButton, ListSkeleton, PageHeader, Segmented, StatusBadge } from '@/components/ui'
import { useConfirm } from '@/components/confirm'
import { useDecisao, useSemanaFechada } from '@/api/hooks'
import { SemanaFechadaAviso } from '@/components/SemanaFechada'
import { addDays, formatBRL, formatDataCurta, formatDiaSemana, hojeISO, inicioSemanaPagamento, rotuloTurno } from '@/lib/format'

export function JornadasPage() {
  const qc = useQueryClient()
  const toast = useToast()
  const [inicio, setInicio] = useState(() => inicioSemanaPagamento(hojeISO()))
  const [form, setForm] = useState<{ aberto: boolean; jornada?: Jornada }>({ aberto: false })
  const fim = addDays(inicio, 6)
  const q = useQuery({ queryKey: ['jornadas', inicio], queryFn: () => api.get<Jornada[]>('/jornadas', { inicio, fim }) })
  const confirmar = useConfirm()
  const decidir = useDecisao('jornadas')
  const fechada = useSemanaFechada(inicio)
  const [filtro, setFiltro] = useState<'todos' | 'PENDENTE'>('todos')

  const excluir = useMutation({
    mutationFn: (id: number) => api.delete(`/jornadas/${id}`),
    onSuccess: () => {
      toast.ok('Registro excluído')
      invalidarOperacional(qc)
    },
    onError: toast.erro,
  })

  async function remover(j: Jornada) {
    if (await confirmar({ titulo: 'Excluir registro?', mensagem: `O dia de ${j.motoboyNome} em ${formatDataCurta(j.data)} sai da folha.`, confirmar: 'Excluir', perigo: true })) {
      excluir.mutate(j.id)
    }
  }

  const lista = (q.data ?? []).filter((j) => filtro === 'todos' || j.status === filtro)
  const pendentes = q.data?.filter((j) => j.status === 'PENDENTE').length ?? 0
  const total = q.data?.filter((j) => j.status !== 'REJEITADO').reduce((s, j) => s + j.valorTotal, 0) ?? 0

  return (
    <div>
      <PageHeader title="Turnos dos motoboys" subtitle="Lance pelo motoboy que esqueceu e corrija registros."
        actions={<Button icon={<Plus className="size-4" />} onClick={() => setForm({ aberto: true })}>Lançar turno</Button>} />
      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <SemanaNav inicio={inicio} onChange={setInicio} />
        <Segmented size="sm" value={filtro} onChange={setFiltro}
          options={[{ value: 'todos', label: 'Todos' }, { value: 'PENDENTE', label: `Pendentes${pendentes ? ` (${pendentes})` : ''}` }]} />
      </div>
      {fechada && <SemanaFechadaAviso fechamento={fechada} />}
      {q.isPending ? <ListSkeleton rows={5} /> : q.error ? <ErrorBox error={q.error} onRetry={() => q.refetch()} /> : lista.length === 0 ? (
        <EmptyState icon={<CalendarCheck className="size-6" />} title={filtro === 'PENDENTE' ? 'Nada para aprovar' : 'Nenhum turno nesta semana'}
          action={filtro === 'todos' && <Button variant="secondary" icon={<Plus className="size-4" />} onClick={() => setForm({ aberto: true })}>Lançar turno</Button>}>
          {filtro === 'todos' && 'Quando um motoboy registrar o dia, ele aparece aqui para você aprovar.'}
        </EmptyState>
      ) : (
        <>
          <Card padded={false} className="divide-y divide-stone-100">
            {lista.map((j) => (
              <div key={j.id} className="flex flex-wrap items-center gap-x-3 gap-y-2 px-4 py-3 sm:flex-nowrap">
                <div className="w-11 shrink-0 text-center">
                  <p className="text-[11px] font-medium text-stone-500 uppercase">{formatDiaSemana(j.data)}</p>
                  <p className="text-sm font-bold">{formatDataCurta(j.data)}</p>
                </div>
                <Avatar nome={j.motoboyNome} className="hidden sm:inline-flex" />
                <div className="min-w-0 flex-1">
                  <p className="truncate font-medium">{j.motoboyNome}</p>
                  <p className="truncate text-xs text-stone-500">{j.turnos.map((t) => rotuloTurno(t.tipo)).join(' + ')} · {j.quantidadeEntregas} entregas</p>
                </div>
                <div className="text-right">
                  <p className={j.status === 'REJEITADO' ? 'font-semibold text-stone-400 tabular-nums line-through' : 'font-semibold tabular-nums'}>{formatBRL(j.valorTotal)}</p>
                  <StatusBadge status={j.status} />
                </div>
                {!fechada && <div className="flex w-full shrink-0 justify-end gap-1 sm:w-auto">
                  {j.status === 'PENDENTE' && (
                    <>
                      <Button size="sm" variant="success" icon={<Check className="size-4" />} loading={decidir.isPending && decidir.variables?.id === j.id && decidir.variables.status === 'APROVADO'}
                        onClick={() => decidir.mutate({ id: j.id, status: 'APROVADO' })}>Aprovar</Button>
                      <IconButton label="Rejeitar" tone="danger" onClick={() => decidir.mutate({ id: j.id, status: 'REJEITADO' })}><X className="size-4" /></IconButton>
                    </>
                  )}
                  <IconButton label="Editar" onClick={() => setForm({ aberto: true, jornada: j })}><Pencil className="size-4" /></IconButton>
                  <IconButton label="Excluir" tone="danger" onClick={() => remover(j)}><Trash2 className="size-4" /></IconButton>
                </div>}
              </div>
            ))}
          </Card>
          <p className="mt-3 text-right text-sm text-stone-500">Total da semana (sem rejeitados): <b className="text-stone-900 tabular-nums">{formatBRL(total)}</b></p>
        </>
      )}
      {form.aberto && <JornadaForm key={form.jornada?.id ?? 'novo'} open jornada={form.jornada} onClose={() => setForm({ aberto: false })} />}
    </div>
  )
}
