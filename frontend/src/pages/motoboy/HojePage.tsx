import { useEffect, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CalendarClock, Package, TrendingUp, Wallet } from 'lucide-react'
import { api } from '@/api/client'
import type { ConfiguracaoPagamento, Jornada, PainelMotoboy, TipoTurno } from '@/api/types'
import { Button, Card, ErrorBox, Field, Skeleton, Stat, StatsSkeleton, StatusBadge, Textarea } from '@/components/ui'
import { useAuth } from '@/auth/AuthContext'
import { Stepper, TurnosPicker } from '@/components/TurnosPicker'
import { useToast } from '@/components/toast'
import { formatBRL, formatData, formatDataCurta, formatDataLonga, rotuloTurno } from '@/lib/format'

export function HojePage() {
  const painel = useQuery({ queryKey: ['motoboy', 'painel'], queryFn: () => api.get<PainelMotoboy>('/motoboy/painel') })
  const config = useQuery({ queryKey: ['config-pagamento'], queryFn: () => api.get<ConfiguracaoPagamento>('/configuracao-pagamento') })

  const { usuario } = useAuth()

  if (painel.isPending) return <div className="mx-auto flex max-w-xl flex-col gap-5"><Skeleton className="h-12 w-48" /><Skeleton className="h-72 w-full rounded-2xl" /><StatsSkeleton /></div>
  if (painel.error) return <ErrorBox error={painel.error} onRetry={() => painel.refetch()} />
  const p = painel.data

  return (
    <div className="mx-auto flex max-w-xl flex-col gap-5">
      <div>
        <p className="text-sm font-medium text-brand-600 first-letter:uppercase">{formatDataLonga(p.hoje)}</p>
        <h1 className="text-2xl font-bold tracking-tight">Olá, {usuario?.nome.split(' ')[0]}</h1>
      </div>

      <RegistroDoDia jornada={p.jornadaHoje} config={config.data} />

      <div className="grid grid-cols-2 gap-3">
        <Stat label="Ganho da semana" value={formatBRL(p.ganhoSemana)} icon={<TrendingUp className="size-4" />} tone="good" className="col-span-2 sm:col-span-1" />
        <Stat label="Entregas na semana" value={p.entregasSemana} icon={<Package className="size-4" />} />
        <Stat label="Entregas até hoje" value={p.entregasTotalAteHoje} hint="desde o início do sistema" />
        <Stat label="Pagamento" value={formatDataCurta(p.dataPagamento)} icon={<CalendarClock className="size-4" />}
          hint={`semana ${formatData(p.inicioSemana)} a ${formatData(p.fimSemana)}`} />
      </div>
      <p className="flex items-center gap-1.5 text-xs text-stone-500">
        <Wallet className="size-3.5" /> O ganho mostra o que foi registrado; registros rejeitados não contam.
      </p>
    </div>
  )
}

function RegistroDoDia({ jornada, config }: { jornada: Jornada | null; config?: ConfiguracaoPagamento }) {
  const qc = useQueryClient()
  const toast = useToast()
  const [turnos, setTurnos] = useState<TipoTurno[]>([])
  const [entregas, setEntregas] = useState(0)
  const [obs, setObs] = useState('')
  const [editando, setEditando] = useState(false)

  useEffect(() => {
    setTurnos(jornada?.turnos.map((t) => t.tipo) ?? [])
    setEntregas(jornada?.quantidadeEntregas ?? 0)
    setObs(jornada?.observacao ?? '')
    setEditando(!jornada)
  }, [jornada])

  const salvar = useMutation({
    mutationFn: () => {
      const body = { turnos, quantidadeEntregas: entregas, observacao: obs || null }
      return jornada ? api.put<Jornada>(`/jornadas/${jornada.id}`, body) : api.post<Jornada>('/jornadas', body)
    },
    onSuccess: () => {
      toast.ok('Dia registrado! Agora é só aguardar a aprovação do gerente.')
      qc.invalidateQueries({ queryKey: ['motoboy'] })
    },
  })

  const previsto = config
    ? turnos.reduce((s, t) => s + (t === 'MANHA' ? config.valorManha : t === 'TARDE' ? config.valorTarde : config.valorNoite), 0) +
      entregas * config.valorPorEntrega
    : null

  if (jornada && !editando) {
    return (
      <Card className="flex flex-col gap-3 border-l-4 border-l-emerald-500">
        <div className="flex items-center justify-between">
          <h2 className="font-semibold">Registro de hoje</h2>
          <StatusBadge status={jornada.status} />
        </div>
        <div className="flex flex-wrap gap-2">
          {jornada.turnos.map((t) => (
            <span key={t.tipo} className="rounded-xl bg-stone-100 px-3 py-1.5 text-sm">
              {rotuloTurno(t.tipo)} · {formatBRL(t.valor)}
            </span>
          ))}
        </div>
        <div className="flex items-end justify-between">
          <p className="text-sm text-stone-600">{jornada.quantidadeEntregas} entregas · {formatBRL(jornada.valorEntregas)}</p>
          <p className="text-2xl font-bold">{formatBRL(jornada.valorTotal)}</p>
        </div>
        {jornada.status === 'PENDENTE' && (
          <Button variant="secondary" onClick={() => setEditando(true)}>Corrigir registro</Button>
        )}
      </Card>
    )
  }

  return (
    <Card className="flex flex-col gap-5">
      <div>
        <h2 className="font-semibold">Quais turnos você trabalhou hoje?</h2>
        <p className="text-sm text-stone-500">Toque para marcar. Pode marcar mais de um.</p>
      </div>
      <TurnosPicker value={turnos} onChange={setTurnos} config={config} />
      <Field label="Total de entregas do dia">
        <Stepper value={entregas} onChange={setEntregas} label="Total de entregas" />
      </Field>
      <Field label="Observação (opcional)">
        <Textarea value={obs} onChange={(e) => setObs(e.target.value)} maxLength={500} placeholder="Ex.: saí mais cedo" />
      </Field>
      <ErrorBox error={salvar.error} />
      <div className="flex items-center justify-between gap-3">
        {previsto !== null && (
          <div>
            <p className="text-xs text-stone-500">Valor do dia</p>
            <p className="text-xl font-bold">{formatBRL(previsto)}</p>
          </div>
        )}
        <Button size="lg" className="flex-1" disabled={turnos.length === 0} loading={salvar.isPending} onClick={() => salvar.mutate()}>
          {jornada ? 'Salvar correção' : 'Registrar meu dia'}
        </Button>
      </div>
    </Card>
  )
}
