import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { Bike, Boxes, CalendarCheck, Check, ShoppingCart, Wallet, X } from 'lucide-react'
import { api } from '@/api/client'
import { useDecisao } from '@/api/hooks'
import type { Jornada, ResumoGestor, Vale } from '@/api/types'
import { Button, Card, EmptyState, ErrorBox, PageHeader, Spinner, Stat } from '@/components/ui'
import { formatBRL, formatData, formatDataCurta, rotuloTurno } from '@/lib/format'

export function InicioGestorPage() {
  const resumo = useQuery({ queryKey: ['resumo-gestor'], queryFn: () => api.get<ResumoGestor>('/financeiro/resumo-gestor') })
  const jornadas = useQuery({ queryKey: ['jornadas', 'pendentes'], queryFn: () => api.get<Jornada[]>('/jornadas/pendentes') })
  const vales = useQuery({ queryKey: ['vales', 'pendentes'], queryFn: () => api.get<Vale[]>('/vales/pendentes') })
  const decidirJornada = useDecisao('jornadas')
  const decidirVale = useDecisao('vales')

  if (resumo.isPending) return <Spinner />
  if (resumo.error) return <ErrorBox error={resumo.error} />
  const r = resumo.data

  return (
    <div>
      <PageHeader title="Início" subtitle={`Semana de pagamento ${formatData(r.inicioSemana)} a ${formatData(r.fimSemana)}`} />

      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        <Stat label="Motoboys hoje" value={formatBRL(r.custoMotoboysHoje)} icon={<Bike className="size-4" />} />
        <Stat label="Motoboys na semana" value={formatBRL(r.custoMotoboysSemana)} hint="inclui pendentes" />
        <Stat label="Vales na semana" value={formatBRL(r.valesSemana)} icon={<Wallet className="size-4" />} hint="aprovados, sem desconto" />
        <Link to="/gestor/estoque/compras">
          <Stat label="Abaixo do mínimo" value={r.itensAbaixoDoMinimo} tone={r.itensAbaixoDoMinimo > 0 ? 'warn' : 'good'}
            icon={<ShoppingCart className="size-4" />} hint={r.itensAbaixoDoMinimo > 0 ? 'ver lista de compras →' : 'estoque ok'} />
        </Link>
      </div>

      <div className="mt-4 grid gap-3 sm:grid-cols-2">
        <Link to="/gestor/estoque/contagem/DIARIA"><Button variant="secondary" className="w-full" icon={<Boxes className="size-4" />}>Contagem diária</Button></Link>
        <Link to="/gestor/jornadas"><Button variant="secondary" className="w-full" icon={<CalendarCheck className="size-4" />}>Lançar turno de motoboy</Button></Link>
      </div>

      <h2 className="mb-3 mt-8 flex items-center gap-2 text-lg font-semibold">
        Turnos para aprovar {r.jornadasPendentes > 0 && <span className="rounded-full bg-amber-100 px-2 text-sm text-amber-800">{r.jornadasPendentes}</span>}
      </h2>
      {jornadas.isPending ? <Spinner /> : jornadas.data?.length === 0 ? (
        <EmptyState title="Nada pendente" icon={<Check className="size-7" />}>Todos os turnos estão aprovados.</EmptyState>
      ) : (
        <div className="grid gap-3 md:grid-cols-2">
          {jornadas.data?.map((j) => (
            <Card key={j.id} className="flex flex-col gap-3">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <p className="font-semibold">{j.motoboyNome}</p>
                  <p className="text-sm text-stone-500">{formatDataCurta(j.data)} · {j.turnos.map((t) => rotuloTurno(t.tipo)).join(' + ')} · {j.quantidadeEntregas} entregas</p>
                  {j.observacao && <p className="mt-1 text-xs text-stone-500">“{j.observacao}”</p>}
                </div>
                <p className="text-lg font-bold">{formatBRL(j.valorTotal)}</p>
              </div>
              <div className="flex gap-2">
                <Button variant="success" className="flex-1" icon={<Check className="size-4" />} loading={decidirJornada.isPending && decidirJornada.variables?.id === j.id}
                  onClick={() => decidirJornada.mutate({ id: j.id, status: 'APROVADO' })}>Aprovar</Button>
                <Button variant="danger" icon={<X className="size-4" />} onClick={() => decidirJornada.mutate({ id: j.id, status: 'REJEITADO' })}>Rejeitar</Button>
              </div>
            </Card>
          ))}
        </div>
      )}

      <h2 className="mb-3 mt-8 flex items-center gap-2 text-lg font-semibold">
        Vales para aprovar {r.valesPendentes > 0 && <span className="rounded-full bg-amber-100 px-2 text-sm text-amber-800">{r.valesPendentes}</span>}
      </h2>
      {vales.data?.length === 0 ? (
        <EmptyState title="Nenhum vale pendente" />
      ) : (
        <div className="grid gap-3 md:grid-cols-2">
          {vales.data?.map((v) => (
            <Card key={v.id} className="flex items-center justify-between gap-3">
              <div className="min-w-0">
                <p className="font-semibold">{v.motoboyNome} · {formatBRL(v.valor)}</p>
                <p className="truncate text-sm text-stone-500">{formatDataCurta(v.data)}{v.observacao ? ` · ${v.observacao}` : ''}</p>
              </div>
              <div className="flex shrink-0 gap-1">
                <Button size="sm" variant="success" onClick={() => decidirVale.mutate({ id: v.id, status: 'APROVADO' })} aria-label="Aprovar vale"><Check className="size-4" /></Button>
                <Button size="sm" variant="danger" onClick={() => decidirVale.mutate({ id: v.id, status: 'REJEITADO' })} aria-label="Rejeitar vale"><X className="size-4" /></Button>
              </div>
            </Card>
          ))}
        </div>
      )}
    </div>
  )
}
