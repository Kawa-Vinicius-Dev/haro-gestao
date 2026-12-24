import { useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { api } from '@/api/client'
import { invalidarOperacional, useConfigPagamento, useMotoboys } from '@/api/hooks'
import type { Jornada, TipoTurno } from '@/api/types'
import { useToast } from './toast'
import { Stepper, TurnosPicker } from './TurnosPicker'
import { Button, ErrorBox, Field, Input, Select, Sheet, Textarea } from './ui'
import { hojeISO } from '@/lib/format'

/** Lançamento (ou edição) de um dia de trabalho pelo gestor. Lançamentos do gestor já entram aprovados. */
export function JornadaForm({ jornada, open, onClose }: { jornada?: Jornada; open: boolean; onClose: () => void }) {
  const qc = useQueryClient()
  const toast = useToast()
  const motoboys = useMotoboys()
  const config = useConfigPagamento()
  const [motoboyId, setMotoboyId] = useState<string>(jornada ? String(jornada.motoboyId) : '')
  const [data, setData] = useState(jornada?.data ?? hojeISO())
  const [turnos, setTurnos] = useState<TipoTurno[]>(jornada?.turnos.map((t) => t.tipo) ?? [])
  const [entregas, setEntregas] = useState(jornada?.quantidadeEntregas ?? 0)
  const [obs, setObs] = useState(jornada?.observacao ?? '')

  const salvar = useMutation({
    mutationFn: () =>
      jornada
        ? api.put<Jornada>(`/jornadas/${jornada.id}`, { turnos, quantidadeEntregas: entregas, observacao: obs || null })
        : api.post<Jornada>('/jornadas', { motoboyId: Number(motoboyId), data, turnos, quantidadeEntregas: entregas, observacao: obs || null }),
    onSuccess: () => {
      toast.ok(jornada ? 'Registro atualizado' : 'Turno lançado e aprovado')
      invalidarOperacional(qc)
      onClose()
    },
  })

  return (
    <Sheet open={open} onClose={onClose} title={jornada ? `Editar dia de ${jornada.motoboyNome}` : 'Lançar turno'}
      footer={<Button className="flex-1" size="lg" loading={salvar.isPending} disabled={turnos.length === 0 || (!jornada && !motoboyId)} onClick={() => salvar.mutate()}>Salvar</Button>}>
      <div className="flex flex-col gap-4">
        {!jornada && (
          <div className="grid grid-cols-2 gap-3">
            <Field label="Motoboy">
              <Select value={motoboyId} onChange={(e) => setMotoboyId(e.target.value)}>
                <option value="">Selecione…</option>
                {motoboys.data?.map((m) => <option key={m.id} value={m.id}>{m.nome}</option>)}
              </Select>
            </Field>
            <Field label="Dia">
              <Input type="date" max={hojeISO()} value={data} onChange={(e) => setData(e.target.value)} />
            </Field>
          </div>
        )}
        <Field label="Turnos"><TurnosPicker value={turnos} onChange={setTurnos} config={jornada ? undefined : config.data} /></Field>
        <Field label="Total de entregas"><Stepper value={entregas} onChange={setEntregas} label="Total de entregas" /></Field>
        <Field label="Observação"><Textarea value={obs} onChange={(e) => setObs(e.target.value)} maxLength={500} /></Field>
        {jornada && <p className="text-xs text-stone-500">Turnos que já existiam mantêm o valor da época; turnos novos usam o valor atual.</p>}
        <ErrorBox error={salvar.error} />
      </div>
    </Sheet>
  )
}
