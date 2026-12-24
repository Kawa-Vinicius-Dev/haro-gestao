import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { AlertTriangle, Bike, Boxes, Check, ChevronRight, ClipboardList, Plus, Receipt, ShoppingCart, Wallet, X } from 'lucide-react'
import { api } from '@/api/client'
import { useDecisao, usePodeAlterarVales } from '@/api/hooks'
import type { Jornada, ResumoGestor, Vale } from '@/api/types'
import { useAuth } from '@/auth/AuthContext'
import { Avatar, Button, Card, CardHeader, ErrorBox, IconButton, ListSkeleton, PageHeader, Stat, StatsSkeleton, cx } from '@/components/ui'
import { formatBRL, formatData, formatDataCurta, rotuloTurno } from '@/lib/format'

function saudacao() {
  const h = new Date().getHours()
  return h < 12 ? 'Bom dia' : h < 18 ? 'Boa tarde' : 'Boa noite'
}

export function InicioGestorPage() {
  const { usuario } = useAuth()
  const resumo = useQuery({ queryKey: ['resumo-gestor'], queryFn: () => api.get<ResumoGestor>('/financeiro/resumo-gestor') })
  const jornadas = useQuery({ queryKey: ['jornadas', 'pendentes'], queryFn: () => api.get<Jornada[]>('/jornadas/pendentes') })
  const vales = useQuery({ queryKey: ['vales', 'pendentes'], queryFn: () => api.get<Vale[]>('/vales/pendentes') })
  const decidirJornada = useDecisao('jornadas')
  const decidirVale = useDecisao('vales')
  const podeAlterarVales = usePodeAlterarVales()

  const r = resumo.data
  const nadaPendente = jornadas.data?.length === 0 && vales.data?.length === 0

  return (
    <div>
      <PageHeader title={`${saudacao()}, ${usuario?.nome.split(' ')[0]}`}
        subtitle={r ? `Semana de pagamento ${formatData(r.inicioSemana)} a ${formatData(r.fimSemana)}` : ' '} />

      {r && !r.faturamentoOntemLancado && (
        <Link to="/gestor/faturamento" className="mb-3 flex items-center gap-3 rounded-2xl bg-amber-50 px-4 py-3 text-sm text-amber-900 ring-1 ring-amber-200 hover:bg-amber-100">
          <AlertTriangle className="size-5 shrink-0" />
          <span className="flex-1"><b>Faltou o faturamento de ontem.</b> Dá para lançar até o fim de hoje.</span>
          <ChevronRight className="size-4" />
        </Link>
      )}
      {r && (
        <Link to="/gestor/faturamento" className="mb-3 flex items-center gap-3 rounded-2xl bg-white px-4 py-3 ring-1 ring-stone-200/80 transition hover:ring-stone-300">
          <span className="flex size-10 shrink-0 items-center justify-center rounded-xl bg-brand-50 text-brand-700"><Receipt className="size-5" /></span>
          <span className="min-w-0 flex-1">
            <span className="block text-sm text-stone-500">Faturamento de hoje</span>
            <span className="block font-semibold">{r.faturamentoHoje != null ? formatBRL(r.faturamentoHoje) : 'Ainda não lançado'}</span>
          </span>
          <span className="text-right text-xs text-stone-500">no mês<br /><b className="text-sm text-stone-900 tabular-nums">{formatBRL(r.faturamentoMes)}</b></span>
          <ChevronRight className="size-4 text-stone-400" />
        </Link>
      )}
      {resumo.isPending ? <StatsSkeleton /> : resumo.error ? <ErrorBox error={resumo.error} onRetry={() => resumo.refetch()} /> : r && (
        <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
          <Stat label="Motoboys hoje" value={formatBRL(r.custoMotoboysHoje)} icon={<Bike className="size-4" />} />
          <Stat label="Motoboys na semana" value={formatBRL(r.custoMotoboysSemana)} hint="inclui pendentes" icon={<ClipboardList className="size-4" />} />
          <Stat label="Vales na semana" value={formatBRL(r.valesSemana)} icon={<Wallet className="size-4" />} hint="aprovados, sem desconto" />
          <Link to="/gestor/estoque/compras" className="rounded-2xl transition hover:-translate-y-0.5">
            <Stat label="Abaixo do mínimo" value={r.itensAbaixoDoMinimo} tone={r.itensAbaixoDoMinimo > 0 ? 'warn' : 'good'}
              icon={<ShoppingCart className="size-4" />} hint={r.itensAbaixoDoMinimo > 0 ? 'ver lista de compras →' : 'estoque em dia'} />
          </Link>
        </div>
      )}

      <div className="mt-4 grid grid-cols-2 gap-3 lg:grid-cols-4">
        <Atalho to="/gestor/estoque/contagem/DIARIA" icon={<Boxes className="size-5" />} titulo="Contagem diária" />
        <Atalho to="/gestor/jornadas" icon={<Plus className="size-5" />} titulo="Lançar turno" />
        <Atalho to="/gestor/vales" icon={<Wallet className="size-5" />} titulo={podeAlterarVales ? 'Lançar vale' : 'Ver vales'} />
        <Atalho to="/gestor/folha" icon={<ClipboardList className="size-5" />} titulo="Folha da semana" />
      </div>

      <div className="mt-8 grid gap-6 xl:grid-cols-2">
        <section>
          <CardHeader title={<span className="flex items-center gap-2">Turnos para aprovar {r && r.jornadasPendentes > 0 && <Contador n={r.jornadasPendentes} />}</span>}
            actions={<Link to="/gestor/jornadas" className="text-sm font-medium text-brand-700">Ver todos</Link>} />
          {jornadas.isPending ? <ListSkeleton rows={2} /> : jornadas.error ? <ErrorBox error={jornadas.error} /> : jornadas.data.length === 0 ? (
            <Tudo texto="Nenhum turno aguardando." />
          ) : (
            <div className="flex flex-col gap-3">
              {jornadas.data.map((j) => (
                <Card key={j.id} className="flex flex-col gap-3">
                  <div className="flex items-start gap-3">
                    <Avatar nome={j.motoboyNome} />
                    <div className="min-w-0 flex-1">
                      <p className="font-semibold">{j.motoboyNome}</p>
                      <p className="text-sm text-stone-500">{formatDataCurta(j.data)} · {j.turnos.map((t) => rotuloTurno(t.tipo)).join(' + ')} · {j.quantidadeEntregas} entregas</p>
                      {j.observacao && <p className="mt-1 text-xs text-stone-500 italic">“{j.observacao}”</p>}
                    </div>
                    <p className="text-lg font-bold tabular-nums">{formatBRL(j.valorTotal)}</p>
                  </div>
                  <div className="flex gap-2">
                    <Button variant="success" className="flex-1" icon={<Check className="size-4" />}
                      loading={decidirJornada.isPending && decidirJornada.variables?.id === j.id && decidirJornada.variables.status === 'APROVADO'}
                      onClick={() => decidirJornada.mutate({ id: j.id, status: 'APROVADO' })}>Aprovar</Button>
                    <Button variant="secondary" icon={<X className="size-4 text-red-600" />}
                      loading={decidirJornada.isPending && decidirJornada.variables?.id === j.id && decidirJornada.variables.status === 'REJEITADO'}
                      onClick={() => decidirJornada.mutate({ id: j.id, status: 'REJEITADO' })}>Rejeitar</Button>
                  </div>
                </Card>
              ))}
            </div>
          )}
        </section>

        <section>
          <CardHeader title={<span className="flex items-center gap-2">Vales para aprovar {r && r.valesPendentes > 0 && <Contador n={r.valesPendentes} />}</span>}
            actions={<Link to="/gestor/vales" className="text-sm font-medium text-brand-700">Ver todos</Link>} />
          {vales.isPending ? <ListSkeleton rows={2} /> : vales.error ? <ErrorBox error={vales.error} /> : vales.data.length === 0 ? (
            <Tudo texto="Nenhum vale aguardando." />
          ) : (
            <Card padded={false} className="divide-y divide-stone-100">
              {vales.data.map((v) => (
                <div key={v.id} className="flex items-center gap-3 px-4 py-3">
                  <Avatar nome={v.motoboyNome} />
                  <div className="min-w-0 flex-1">
                    <p className="font-semibold">{v.motoboyNome} · <span className="tabular-nums">{formatBRL(v.valor)}</span></p>
                    <p className="truncate text-sm text-stone-500">{formatDataCurta(v.data)}{v.observacao ? ` · ${v.observacao}` : ''}</p>
                  </div>
                  {podeAlterarVales && <div className="flex shrink-0 gap-1">
                    <Button size="sm" variant="success" icon={<Check className="size-4" />} onClick={() => decidirVale.mutate({ id: v.id, status: 'APROVADO' })}>Aprovar</Button>
                    <IconButton label="Rejeitar vale" tone="danger" onClick={() => decidirVale.mutate({ id: v.id, status: 'REJEITADO' })}><X className="size-4" /></IconButton>
                  </div>}
                </div>
              ))}
            </Card>
          )}
        </section>
      </div>

      {nadaPendente && r && r.itensAbaixoDoMinimo > 0 && (
        <Link to="/gestor/estoque/compras" className="mt-6 flex items-center gap-3 rounded-2xl bg-amber-50 px-4 py-3 text-sm text-amber-900 ring-1 ring-amber-200">
          <AlertTriangle className="size-5 shrink-0" />
          <span className="flex-1">{r.itensAbaixoDoMinimo} {r.itensAbaixoDoMinimo === 1 ? 'item está' : 'itens estão'} abaixo do mínimo.</span>
          <ChevronRight className="size-4" />
        </Link>
      )}
    </div>
  )
}

function Contador({ n }: { n: number }) {
  return <span className="rounded-full bg-amber-100 px-2 text-sm font-semibold text-amber-800 tabular-nums">{n}</span>
}

function Tudo({ texto }: { texto: string }) {
  return (
    <div className="flex items-center gap-3 rounded-2xl bg-emerald-50/70 px-4 py-4 text-sm text-emerald-800 ring-1 ring-emerald-100">
      <span className="flex size-8 items-center justify-center rounded-full bg-emerald-100"><Check className="size-4" /></span>
      {texto}
    </div>
  )
}

function Atalho({ to, icon, titulo }: { to: string; icon: React.ReactNode; titulo: string }) {
  return (
    <Link to={to} className={cx('flex items-center gap-3 rounded-2xl bg-white p-3 ring-1 ring-stone-200 transition hover:ring-stone-300 active:scale-[0.99]')}>
      <span className="flex size-10 items-center justify-center rounded-xl bg-brand-50 text-brand-700">{icon}</span>
      <span className="text-sm leading-tight font-semibold">{titulo}</span>
    </Link>
  )
}
