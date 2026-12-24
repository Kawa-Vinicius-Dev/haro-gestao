import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { AlertTriangle, ArrowDownRight, ArrowUpRight, Bike, Receipt, TrendingDown, TrendingUp, Wallet } from 'lucide-react'
import { api } from '@/api/client'
import type { DashboardFinanceiro, ResumoGestor } from '@/api/types'
import { PeriodoPicker, periodoDe } from '@/components/PeriodoPicker'
import { Link } from 'react-router'
import { Card, CardHeader, EmptyState, ErrorBox, PageHeader, Stat, StatsSkeleton, cx } from '@/components/ui'
import { formatBRL, formatData, formatDataCurta, formatDiaSemana, variacaoPercentual } from '@/lib/format'

const COR_RECEITA = '#059669'
const COR_DESPESA = '#dc2626'

export function DashboardPage() {
  const [periodo, setPeriodo] = useState(() => periodoDe('mes'))
  const q = useQuery({
    queryKey: ['dashboard', periodo.inicio, periodo.fim],
    queryFn: () => api.get<DashboardFinanceiro>('/financeiro/dashboard', { inicio: periodo.inicio, fim: periodo.fim }),
    enabled: periodo.inicio <= periodo.fim,
  })
  const resumo = useQuery({ queryKey: ['resumo-gestor'], queryFn: () => api.get<ResumoGestor>('/financeiro/resumo-gestor') })

  return (
    <div>
      <PageHeader title="Visão geral" subtitle={q.data && `${formatData(q.data.inicio)} a ${formatData(q.data.fim)}`}
        actions={<Link to="/dono/financeiro" className="text-sm font-semibold text-brand-700 hover:underline">Lançar receita ou despesa →</Link>} />
      <div className="mb-5"><PeriodoPicker value={periodo} onChange={setPeriodo} /></div>

      {q.isPending ? <StatsSkeleton /> : q.error ? <ErrorBox error={q.error} onRetry={() => q.refetch()} /> : <Conteudo d={q.data} />}

      {resumo.data && (
        <>
        <h2 className="mt-8 mb-3 font-semibold text-stone-900">Operação da loja</h2>
        <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
          <Stat label="Turnos aguardando aprovação" value={resumo.data.jornadasPendentes} tone={resumo.data.jornadasPendentes ? 'warn' : 'default'} />
          <Stat label="Vales aguardando aprovação" value={resumo.data.valesPendentes} tone={resumo.data.valesPendentes ? 'warn' : 'default'} />
          <Stat label="Motoboys na semana" value={formatBRL(resumo.data.custoMotoboysSemana)} hint="inclui pendentes" />
          <Stat label="Itens abaixo do mínimo" value={resumo.data.itensAbaixoDoMinimo} tone={resumo.data.itensAbaixoDoMinimo ? 'bad' : 'good'} />
        </div>
        </>
      )}
    </div>
  )
}

function Conteudo({ d }: { d: DashboardFinanceiro }) {
  const margem = d.receitas > 0 ? (d.saldo / d.receitas) * 100 : null
  const serie = d.porDia.map((p) => ({ ...p, dia: formatDataCurta(p.data) }))
  const maiorDespesa = Math.max(1, ...d.despesasPorCategoria.map((c) => c.valor))

  const vazio = d.receitas === 0 && d.despesasTotais === 0
  if (vazio) {
    return (
      <EmptyState title="Ainda sem movimento neste período" action={<Link to="/dono/financeiro" className="text-sm font-semibold text-brand-700">Fazer o primeiro lançamento →</Link>}>
        O faturamento entra quando o gerente lança o fechamento de caixa. Despesas você lança aqui, e o custo dos motoboys entra sozinho pelos turnos aprovados.
      </EmptyState>
    )
  }

  return (
    <div className="flex flex-col gap-4">
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        <Stat label="Receitas" value={formatBRL(d.receitas)} icon={<TrendingUp className="size-4" />}
          hint={<Comparacao atual={d.receitas} anterior={d.periodoAnterior.receitas} />} />
        <Stat label="Despesas" value={formatBRL(d.despesasTotais)} icon={<TrendingDown className="size-4" />}
          hint={<Comparacao atual={d.despesasTotais} anterior={d.periodoAnterior.despesas} inverso />} />
        <Stat label="Resultado" value={formatBRL(d.saldo)} tone={d.saldo >= 0 ? 'good' : 'bad'} icon={<Wallet className="size-4" />}
          hint={margem != null ? `margem ${margem.toFixed(1).replace('.', ',')}%` : 'sem receitas no período'} />
        <Stat label="Motoboys" value={formatBRL(d.custoMotoboys)} icon={<Bike className="size-4" />}
          hint={d.faturamento > 0 ? `${((d.custoMotoboys / d.faturamento) * 100).toFixed(1).replace('.', ',')}% do faturamento`
            : d.despesasTotais > 0 ? `${((d.custoMotoboys / d.despesasTotais) * 100).toFixed(0)}% das despesas` : 'automático pelos turnos'} />
      </div>

      <Card>
        <CardHeader icon={<Receipt className="size-4" />} title="Faturamento da loja" subtitle="lançado pelo gerente no fechamento de caixa"
          actions={<Link to="/gestor/faturamento" className="text-sm font-semibold text-brand-700 hover:underline">Ver dias →</Link>} />
        <dl className="grid grid-cols-2 gap-x-4 gap-y-3 sm:grid-cols-4">
          <div><dt className="text-xs text-stone-500">Bruto no período</dt><dd className="text-lg font-bold tabular-nums">{formatBRL(d.faturamento)}</dd></div>
          <div><dt className="text-xs text-stone-500">Taxas iFood e 99 Food</dt><dd className="text-lg font-bold text-red-700 tabular-nums">{formatBRL(d.taxasPlataformas)}</dd></div>
          <div><dt className="text-xs text-stone-500">A receber das plataformas</dt><dd className="text-lg font-bold tabular-nums">{formatBRL(d.plataformasAReceber)}</dd><p className="text-[11px] text-stone-500">sem repasse lançado</p></div>
          <div><dt className="text-xs text-stone-500">Outras receitas</dt><dd className="text-lg font-bold tabular-nums">{formatBRL(d.receitas - d.faturamento)}</dd><p className="text-[11px] text-stone-500">lançadas por você</p></div>
        </dl>
        {d.diasSemFaturamento.length > 0 && (
          <p className="mt-3 flex flex-wrap items-center gap-1.5 rounded-xl bg-amber-50 px-3 py-2 text-sm text-amber-900 ring-1 ring-amber-200">
            <AlertTriangle className="size-4" />
            {d.diasSemFaturamento.length === 1 ? 'Um dia sem faturamento:' : `${d.diasSemFaturamento.length} dias sem faturamento:`}
            <span className="font-medium">{d.diasSemFaturamento.slice(0, 6).map((x) => `${formatDiaSemana(x)} ${formatDataCurta(x)}`).join(', ')}{d.diasSemFaturamento.length > 6 ? '…' : ''}</span>
          </p>
        )}
      </Card>

      <div className="grid gap-4 lg:grid-cols-3">
        <Card className="lg:col-span-2">
          <CardHeader title="Receitas x despesas por dia" />
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={serie} margin={{ left: -12, right: 4 }}>
                <CartesianGrid vertical={false} stroke="#e7e5e4" />
                <XAxis dataKey="dia" tickLine={false} axisLine={false} fontSize={11} interval="preserveStartEnd" />
                <YAxis tickLine={false} axisLine={false} fontSize={11} tickFormatter={(v: number) => (v >= 1000 ? `${Math.round(v / 1000)}k` : String(v))} />
                <Tooltip formatter={(v) => formatBRL(Number(v))} cursor={{ fill: '#f5f5f4' }} contentStyle={{ borderRadius: 12, border: '1px solid #e7e5e4', fontSize: 12 }} />
                <Legend iconType="circle" wrapperStyle={{ fontSize: 12 }} />
                <Bar dataKey="receitas" name="Receitas" fill={COR_RECEITA} radius={[4, 4, 0, 0]} maxBarSize={24} />
                <Bar dataKey="despesas" name="Despesas" fill={COR_DESPESA} radius={[4, 4, 0, 0]} maxBarSize={24} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>

        <Card>
          <CardHeader title="Para onde vai o dinheiro" subtitle="despesas por categoria" />
          {d.despesasPorCategoria.length === 0 ? <p className="text-sm text-stone-500">Sem despesas no período.</p> : (
            <ul className="flex flex-col gap-3">
              {d.despesasPorCategoria.map((c) => (
                <li key={c.categoria}>
                  <div className="mb-1 flex justify-between text-sm">
                    <span>{c.categoria}</span>
                    <span className="font-semibold tabular-nums">{formatBRL(c.valor)} <span className="font-normal text-stone-400">{d.despesasTotais > 0 ? `${Math.round((c.valor / d.despesasTotais) * 100)}%` : ''}</span></span>
                  </div>
                  <div className="h-2 rounded-full bg-stone-100">
                    <div className="h-2 rounded-full bg-brand-500" style={{ width: `${(c.valor / maiorDespesa) * 100}%` }} />
                  </div>
                </li>
              ))}
            </ul>
          )}
        </Card>
      </div>

      <p className="text-xs text-stone-500">
        Comparação com {formatData(d.periodoAnterior.inicio)} a {formatData(d.periodoAnterior.fim)}. O custo com motoboys vem dos turnos aprovados e as taxas do iFood e do 99 Food, dos repasses.
      </p>
    </div>
  )
}

function Comparacao({ atual, anterior, inverso }: { atual: number; anterior: number; inverso?: boolean }) {
  const pct = variacaoPercentual(atual, anterior)
  if (pct == null) return <span>sem base no período anterior</span>
  const subiu = pct >= 0
  const bom = inverso ? !subiu : subiu
  return (
    <span className={cx('inline-flex items-center gap-0.5 font-medium', bom ? 'text-emerald-700' : 'text-red-700')}>
      {subiu ? <ArrowUpRight className="size-3.5" /> : <ArrowDownRight className="size-3.5" />}
      {Math.abs(pct).toFixed(0)}% vs período anterior
    </span>
  )
}
