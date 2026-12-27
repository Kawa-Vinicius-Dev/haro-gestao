import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { AlertTriangle, Bike, ChevronLeft, ChevronRight, Pencil, Plus, Receipt, Trash2 } from 'lucide-react'
import { api } from '@/api/client'
import { invalidarOperacional, useMotoboys } from '@/api/hooks'
import { CANAIS, PLATAFORMAS, rotuloCanal, type CanalVenda, type FaturamentoDia, type FaturamentoPeriodo, type Jornada, type Plataforma, type Repasse } from '@/api/types'
import { useAuth } from '@/auth/AuthContext'
import { useConfirm } from '@/components/confirm'
import { MoneyInput } from '@/components/inputs'
import { useToast } from '@/components/toast'
import { Button, Card, cx, EmptyState, ErrorBox, Field, IconButton, Input, ListSkeleton, PageHeader, Segmented, Sheet, Stat, Textarea } from '@/components/ui'
import { addDays, formatBRL, formatDataCurta, formatDataHora, formatDiaSemana, hojeISO } from '@/lib/format'

type Aba = 'dias' | 'repasses'

const MESES = ['janeiro', 'fevereiro', 'março', 'abril', 'maio', 'junho', 'julho', 'agosto', 'setembro', 'outubro', 'novembro', 'dezembro']

function mesDe(iso: string) {
  const [y, m] = iso.split('-').map(Number)
  const ultimo = new Date(y, m, 0).getDate()
  const mm = String(m).padStart(2, '0')
  const nome = MESES[m - 1]
  return { inicio: `${y}-${mm}-01`, fim: `${y}-${mm}-${ultimo}`, rotulo: `${nome[0].toUpperCase()}${nome.slice(1)} de ${y}` }
}

export function FaturamentoPage() {
  const { usuario } = useAuth()
  const ehDono = usuario?.papel === 'DONO'
  const hoje = hojeISO()
  const [aba, setAba] = useState<Aba>('dias')
  const [novoDia, setNovoDia] = useState(false)
  const [ref, setRef] = useState(hoje)
  const mes = mesDe(ref)
  const mesAtual = mes.inicio === mesDe(hoje).inicio

  return (
    <div>
      <PageHeader title="Faturamento"
        subtitle="Valor bruto do fechamento de caixa, separado por canal. O gerente lança todo dia e pode corrigir até o fim do dia seguinte."
        actions={aba === 'dias' && <Button variant="secondary" icon={<Plus className="size-4" />} onClick={() => setNovoDia(true)}>Lançar dia</Button>} />
      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-1 rounded-2xl bg-white p-1 ring-1 ring-stone-200">
          <button className="rounded-xl p-2 hover:bg-stone-100" aria-label="Mês anterior" onClick={() => setRef(addDays(mes.inicio, -1))}><ChevronLeft className="size-5" /></button>
          <span className="min-w-36 text-center text-sm font-semibold">{mes.rotulo}</span>
          <button className="rounded-xl p-2 hover:bg-stone-100 disabled:opacity-30" aria-label="Próximo mês" disabled={mesAtual} onClick={() => setRef(addDays(mes.fim, 1))}><ChevronRight className="size-5" /></button>
        </div>
        <Segmented<Aba> size="sm" value={aba} onChange={setAba} options={[{ value: 'dias', label: 'Dias' }, { value: 'repasses', label: 'Repasses' }]} />
      </div>
      {aba === 'dias' ? <Dias inicio={mes.inicio} fim={mes.fim} mesAtual={mesAtual} ehDono={ehDono} novoDia={novoDia} onFecharNovoDia={() => setNovoDia(false)} /> : <Repasses inicio={mes.inicio} fim={mes.fim} />}
    </div>
  )
}

/** "sobra R$ 0,22", "falta R$ 1,50" ou "bateu". */
function rotuloDiferenca(v: number) {
  if (v === 0) return 'bateu'
  return `${v > 0 ? 'sobra' : 'falta'} ${formatBRL(Math.abs(v))}`
}

// ---------- dias ----------

function Dias({ inicio, fim, mesAtual, ehDono, novoDia, onFecharNovoDia }: { inicio: string; fim: string; mesAtual: boolean; ehDono: boolean; novoDia: boolean; onFecharNovoDia: () => void }) {
  const hoje = hojeISO()
  const ontem = addDays(hoje, -1)
  const [form, setForm] = useState<{ data: string; dia?: FaturamentoDia } | null>(null)
  const q = useQuery({ queryKey: ['faturamento', inicio, fim], queryFn: () => api.get<FaturamentoPeriodo>('/faturamento', { inicio, fim }) })
  const lancadoHoje = q.data?.dias.some((d) => d.data === hoje)
  /** O gerente só lança dias faltando dentro do prazo (ontem); o dono, qualquer um. */
  const podeLancar = (data: string) => ehDono || data >= ontem

  return (
    <>
      {q.isPending ? <ListSkeleton /> : q.error ? <ErrorBox error={q.error} onRetry={() => q.refetch()} /> : (
        <>
          {mesAtual && !lancadoHoje && (
            <Card className="mb-4 flex flex-wrap items-center gap-3">
              <span className="flex size-10 shrink-0 items-center justify-center rounded-xl bg-brand-50 text-brand-700"><Receipt className="size-5" /></span>
              <div className="min-w-0 flex-1">
                <p className="font-semibold">Faturamento de hoje</p>
                <p className="text-sm text-stone-500">Lance quando fechar o caixa.</p>
              </div>
              <Button className="max-sm:w-full" icon={<Plus className="size-4" />} onClick={() => setForm({ data: hoje })}>Lançar hoje</Button>
            </Card>
          )}
          {q.data.diasSemLancamento.length > 0 && (
            <div role="status" className="mb-4 rounded-2xl bg-amber-50 px-4 py-3 text-sm text-amber-900 ring-1 ring-amber-200">
              <p className="flex items-center gap-2 font-semibold"><AlertTriangle className="size-4" /> {q.data.diasSemLancamento.length === 1 ? 'Um dia ficou sem faturamento' : `${q.data.diasSemLancamento.length} dias ficaram sem faturamento`}</p>
              <div className="mt-2 flex flex-wrap gap-2">
                {q.data.diasSemLancamento.map((d) => podeLancar(d) ? (
                  <button key={d} className="rounded-lg bg-white px-2.5 py-1 font-medium ring-1 ring-amber-300 hover:bg-amber-100" onClick={() => setForm({ data: d })}>
                    {formatDiaSemana(d)} {formatDataCurta(d)} · lançar
                  </button>
                ) : <span key={d} className="rounded-lg bg-white/60 px-2.5 py-1 text-amber-800">{formatDiaSemana(d)} {formatDataCurta(d)}</span>)}
              </div>
              {!ehDono && q.data.diasSemLancamento.some((d) => !podeLancar(d)) && <p className="mt-2 text-xs">Dias fora do prazo só o dono pode lançar.</p>}
            </div>
          )}
          <div className="mb-4 grid grid-cols-2 gap-3 lg:grid-cols-4">
            <Stat label="Total do mês" value={formatBRL(q.data.total)} tone="brand" className="col-span-2 lg:col-span-1"
              hint={q.data.totalPedidos != null ? `${q.data.totalPedidos} pedidos informados` : undefined} />
            {CANAIS.map((c) => <Stat key={c.canal} label={c.rotulo} value={formatBRL(q.data.totalPorCanal[c.canal] ?? 0)} />)}
          </div>
          {q.data.dias.length > 0 && (
            <p className="mb-3 flex flex-wrap gap-x-4 gap-y-1 text-sm text-stone-600">
              <span>Caixa no mês: <b className={cx('tabular-nums', q.data.diferencaCaixa < 0 ? 'text-red-700' : q.data.diferencaCaixa > 0 ? 'text-emerald-700' : 'text-stone-900')}>{rotuloDiferenca(q.data.diferencaCaixa)}</b></span>
              {q.data.diasComDivergencia > 0 && <span className="font-medium text-amber-800">{q.data.diasComDivergencia} {q.data.diasComDivergencia === 1 ? 'dia' : 'dias'} com entregas que não batem com os turnos</span>}
            </p>
          )}
          {q.data.dias.length === 0 ? (
            <EmptyState icon={<Receipt className="size-6" />} title="Nenhum faturamento neste mês">Cada fechamento de caixa vira uma linha aqui.</EmptyState>
          ) : (
            <Card padded={false} className="divide-y divide-stone-100">
              {q.data.dias.map((d) => (
                <div key={d.id} className="flex items-start gap-3 px-4 py-3">
                  <div className="w-11 shrink-0 text-center">
                    <p className="text-[11px] font-medium text-stone-500 uppercase">{formatDiaSemana(d.data)}</p>
                    <p className="text-sm font-bold">{formatDataCurta(d.data)}</p>
                  </div>
                  <div className="min-w-0 flex-1">
                    <p className="text-sm text-stone-600">
                      {CANAIS.filter((c) => d.canais[c.canal]?.valor).map((c) => {
                        const v = d.canais[c.canal]!
                        return `${c.rotulo} ${formatBRL(v.valor)}${v.pedidos != null ? ` (${v.pedidos})` : ''}`
                      }).join(' · ') || 'Sem vendas'}
                    </p>
                    <p className="truncate text-xs text-stone-500">
                      {d.atualizadoPor ? `Corrigido por ${d.atualizadoPor} em ${formatDataHora(d.atualizadoEm!)}` : `Lançado por ${d.lancadoPor}`}
                      {d.observacao ? ` · ${d.observacao}` : ''}
                    </p>
                    {(d.diferencaCaixa != null && d.diferencaCaixa !== 0) && (
                      <p className={cx('mt-0.5 text-xs font-medium', d.diferencaCaixa < 0 ? 'text-red-700' : 'text-emerald-700')}>Caixa: {rotuloDiferenca(d.diferencaCaixa)}</p>
                    )}
                    {d.conferencia.filter((c) => c.diferenca !== 0).map((c) => (
                      <p key={c.motoboyId} className="mt-0.5 flex items-start gap-1 text-xs font-medium text-amber-800">
                        <AlertTriangle className="mt-px size-3.5 shrink-0" />
                        {c.nome}: {c.entregasCupom} no cupom, {c.entregasLancadas == null ? 'sem turno lançado' : `${c.entregasLancadas} no turno`}
                      </p>
                    ))}
                  </div>
                  <p className="font-semibold tabular-nums">{formatBRL(d.total)}</p>
                  {d.editavel && <IconButton label={`Editar ${formatDataCurta(d.data)}`} onClick={() => setForm({ data: d.data, dia: d })}><Pencil className="size-4" /></IconButton>}
                </div>
              ))}
            </Card>
          )}
        </>
      )}
      {novoDia && <FaturamentoForm data={hoje} minData={ehDono ? undefined : ontem} onClose={onFecharNovoDia} />}
      {form && <FaturamentoForm key={form.dia?.id ?? form.data} data={form.data} dia={form.dia} minData={ehDono ? undefined : ontem} onClose={() => setForm(null)} />}
    </>
  )
}

function FaturamentoForm({ data: dataInicial, dia, minData, onClose }: { data: string; dia?: FaturamentoDia; minData?: string; onClose: () => void }) {
  const qc = useQueryClient()
  const toast = useToast()
  const confirmar = useConfirm()
  const [data, setData] = useState(dataInicial)
  const [valores, setValores] = useState<Record<CanalVenda, { valor: number | null; pedidos: string }>>(() =>
    Object.fromEntries(CANAIS.map((c) => {
      const v = dia?.canais[c.canal]
      return [c.canal, { valor: v?.valor ?? null, pedidos: v?.pedidos != null ? String(v.pedidos) : '' }]
    })) as Record<CanalVenda, { valor: number | null; pedidos: string }>)
  const [obs, setObs] = useState(dia?.observacao ?? '')
  const [caixa, setCaixa] = useState<'bateu' | 'sobra' | 'falta'>(() =>
    !dia?.diferencaCaixa ? 'bateu' : dia.diferencaCaixa > 0 ? 'sobra' : 'falta')
  const [valorCaixa, setValorCaixa] = useState<number | null>(dia?.diferencaCaixa ? Math.abs(dia.diferencaCaixa) : null)
  const [entregas, setEntregas] = useState<Record<number, string>>(() =>
    Object.fromEntries((dia?.conferencia ?? []).map((c) => [c.motoboyId, String(c.entregasCupom)])))
  const motoboys = useMotoboys()
  const turnos = useQuery({ queryKey: ['jornadas', data, data], queryFn: () => api.get<Jornada[]>('/jornadas', { inicio: data, fim: data }), enabled: !!data })
  /** Motoboys ativos mais quem já estava no cupom deste dia (pode ter sido desativado depois). */
  const entregadores = [
    ...(motoboys.data ?? []).map((m) => ({ id: m.id, nome: m.nome })),
    ...(dia?.conferencia ?? []).filter((c) => !motoboys.data?.some((m) => m.id === c.motoboyId)).map((c) => ({ id: c.motoboyId, nome: c.nome })),
  ]
  const lancadas = (id: number) => turnos.data?.filter((j) => j.motoboyId === id && j.status !== 'REJEITADO')
    .reduce<number | null>((s, j) => (s ?? 0) + j.quantidadeEntregas, null) ?? null
  const total = CANAIS.reduce((s, c) => s + (valores[c.canal].valor ?? 0), 0)
  const preenchido = CANAIS.some((c) => valores[c.canal].valor != null)
  const mudar = (canal: CanalVenda, parcial: Partial<{ valor: number | null; pedidos: string }>) =>
    setValores((s) => ({ ...s, [canal]: { ...s[canal], ...parcial } }))

  const salvar = useMutation({
    mutationFn: () => {
      // Canal em branco vai como zero, para o dia ficar completo (ex.: nenhum pedido no 99 Food).
      const canais = Object.fromEntries(CANAIS.map((c) => [c.canal, {
        valor: valores[c.canal].valor ?? 0,
        pedidos: valores[c.canal].pedidos === '' ? null : Number(valores[c.canal].pedidos),
      }]))
      const diferencaCaixa = caixa === 'bateu' ? 0 : (caixa === 'falta' ? -1 : 1) * (valorCaixa ?? 0)
      const entregadoresBody = Object.entries(entregas).filter(([, v]) => v !== '').map(([id, v]) => ({ motoboyId: Number(id), entregas: Number(v) }))
      const body = { data, canais, diferencaCaixa, entregadores: entregadoresBody, observacao: obs.trim() || null }
      return dia ? api.put<FaturamentoDia>(`/faturamento/${dia.id}`, body) : api.post<FaturamentoDia>('/faturamento', body)
    },
    onSuccess: () => { toast.ok('Faturamento salvo'); invalidarOperacional(qc); onClose() },
  })
  const excluir = useMutation({
    mutationFn: () => api.delete(`/faturamento/${dia!.id}`),
    onSuccess: () => { toast.ok('Faturamento excluído'); invalidarOperacional(qc); onClose() },
    onError: toast.erro,
  })

  async function remover() {
    if (await confirmar({ titulo: 'Excluir faturamento?', mensagem: `O faturamento de ${formatDataCurta(data)} sai do dashboard.`, confirmar: 'Excluir', perigo: true })) excluir.mutate()
  }

  return (
    <Sheet open onClose={onClose} title={dia ? `Faturamento de ${formatDataCurta(dia.data)}` : 'Lançar faturamento'}
      description="Copie do cupom de fechamento, em Canais de venda: valor bruto e pedidos. As taxas das plataformas saem do repasse."
      footer={<>
        {dia && <Button variant="secondary" icon={<Trash2 className="size-4 text-red-600" />} loading={excluir.isPending} onClick={remover}>Excluir</Button>}
        <Button className="flex-1" size="lg" loading={salvar.isPending} disabled={!preenchido || !data || (caixa !== 'bateu' && !valorCaixa)} onClick={() => salvar.mutate()}>Salvar {formatBRL(total)}</Button>
      </>}>
      <div className="flex flex-col gap-4">
        <Field label="Dia" required hint={minData ? 'O gerente lança hoje ou ontem. Dias anteriores, só o dono.' : undefined}>
          <Input type="date" value={data} min={minData} max={hojeISO()} disabled={!!dia} onChange={(e) => setData(e.target.value)} />
        </Field>
        {CANAIS.map((c) => (
          <div key={c.canal} className="grid grid-cols-[1fr_6.5rem] gap-3">
            <Field label={c.rotulo}>
              <MoneyInput value={valores[c.canal].valor} onChange={(v) => mudar(c.canal, { valor: v })} />
            </Field>
            <Field label="Pedidos">
              <Input inputMode="numeric" autoComplete="off" placeholder="opcional" aria-label={`Pedidos ${c.rotulo}`} value={valores[c.canal].pedidos}
                onChange={(e) => mudar(c.canal, { pedidos: e.target.value.replace(/\D/g, '').slice(0, 5) })} />
            </Field>
          </div>
        ))}
        <div className="flex items-center justify-between rounded-xl bg-stone-50 px-4 py-3 text-sm">
          <span className="text-stone-600">Total do dia</span>
          <span className="text-lg font-bold tabular-nums">{formatBRL(total)}</span>
        </div>
        <Field label="Conferência do caixa" hint="Coluna Dife. do cupom: o caixa bateu, sobrou ou faltou?">
          <Segmented full value={caixa} onChange={setCaixa}
            options={[{ value: 'bateu', label: 'Bateu' }, { value: 'sobra', label: 'Sobrou' }, { value: 'falta', label: 'Faltou' }]} />
        </Field>
        {caixa !== 'bateu' && (
          <Field label={caixa === 'sobra' ? 'Valor que sobrou' : 'Valor que faltou'} required>
            <MoneyInput value={valorCaixa} onChange={setValorCaixa} />
          </Field>
        )}
        {entregadores.length > 0 && (
          <fieldset className="flex flex-col gap-2">
            <legend className="mb-1 text-sm font-medium text-stone-700">
              <span className="flex items-center gap-1.5"><Bike className="size-4" /> Entregas por motoboy</span>
              <span className="mt-0.5 block text-xs font-normal text-stone-500">Opcional. Copie de Entregadores no cupom para conferir com os turnos.</span>
            </legend>
            {entregadores.map((m) => {
              const noTurno = lancadas(m.id)
              const digitado = entregas[m.id] ?? ''
              const diferenca = digitado === '' ? null : Number(digitado) - (noTurno ?? 0)
              return (
                <div key={m.id} className="flex items-center gap-3">
                  <div className="min-w-0 flex-1">
                    <p className="truncate text-sm font-medium">{m.nome}</p>
                    <p className={cx('text-xs', diferenca ? 'font-medium text-amber-800' : 'text-stone-500')}>
                      {noTurno == null ? 'sem turno lançado' : `${noTurno} no turno`}
                      {diferenca ? ` · diferença ${diferenca > 0 ? '+' : ''}${diferenca}` : diferenca === 0 ? ' · confere' : ''}
                    </p>
                  </div>
                  <div className="w-24 shrink-0"><Input className="text-right tabular-nums" inputMode="numeric" autoComplete="off" placeholder="—" aria-label={`Entregas de ${m.nome} no cupom`} value={digitado}
                    onChange={(e) => setEntregas((s) => ({ ...s, [m.id]: e.target.value.replace(/\D/g, '').slice(0, 4) }))} /></div>
                </div>
              )
            })}
          </fieldset>
        )}
        <Field label="Observação"><Textarea value={obs} onChange={(e) => setObs(e.target.value)} maxLength={500} placeholder="Ex.: loja fechou mais cedo, sangria de R$ 200" /></Field>
        <ErrorBox error={salvar.error} />
      </div>
    </Sheet>
  )
}

// ---------- repasses do iFood ----------

function Repasses({ inicio, fim }: { inicio: string; fim: string }) {
  const [form, setForm] = useState<{ repasse?: Repasse } | null>(null)
  const q = useQuery({ queryKey: ['repasses', inicio, fim], queryFn: () => api.get<Repasse[]>('/faturamento/repasses', { inicio, fim }) })
  const totalTaxa = q.data?.reduce((s, r) => s + r.taxa, 0) ?? 0
  const totalBruto = q.data?.reduce((s, r) => s + r.bruto, 0) ?? 0
  /** Próximo período sugerido por plataforma: o dia seguinte ao último repasse dela. */
  const sugestaoInicio = (p: Plataforma) => {
    const fins = q.data?.filter((r) => r.plataforma === p).map((r) => r.fim).sort()
    return fins?.length ? addDays(fins.at(-1)!, 1) : undefined
  }

  return (
    <>
      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <p className="text-sm text-stone-500">Quando o iFood ou o 99 Food pagar, lance o período e o valor que caiu na conta. A taxa é o bruto do período menos o recebido.</p>
        <Button icon={<Plus className="size-4" />} onClick={() => setForm({})}>Lançar repasse</Button>
      </div>
      {q.isPending ? <ListSkeleton rows={2} /> : q.error ? <ErrorBox error={q.error} onRetry={() => q.refetch()} /> : q.data.length === 0 ? (
        <EmptyState icon={<Receipt className="size-6" />} title="Nenhum repasse neste mês">O iFood e o 99 Food pagam com desconto das taxas. Lance cada pagamento para ver quanto custam.</EmptyState>
      ) : (
        <>
          <div className="mb-4 grid grid-cols-2 gap-3">
            <Stat label="Taxas no mês" value={formatBRL(totalTaxa)} tone="bad"
              hint={PLATAFORMAS.map((p) => `${p.rotulo} ${formatBRL(q.data.filter((r) => r.plataforma === p.canal).reduce((s, r) => s + r.taxa, 0))}`).join(' · ')} />
            <Stat label="% sobre o bruto" value={totalBruto > 0 ? `${((totalTaxa / totalBruto) * 100).toFixed(1).replace('.', ',')}%` : '—'} />
          </div>
          <Card padded={false} className="divide-y divide-stone-100">
            {q.data.map((r) => (
              <div key={r.id} className="flex flex-wrap items-center gap-x-3 gap-y-1 px-4 py-3">
                <div className="min-w-0 flex-1">
                  <p className="font-semibold"><span className="mr-1.5 rounded-md bg-stone-100 px-1.5 py-0.5 text-xs font-semibold text-stone-700">{rotuloCanal(r.plataforma)}</span>{r.inicio === r.fim ? formatDataCurta(r.inicio) : `${formatDataCurta(r.inicio)} a ${formatDataCurta(r.fim)}`}</p>
                  <p className="text-xs text-stone-500">
                    Bruto {formatBRL(r.bruto)} · recebido {formatBRL(r.valorRecebido)} em {formatDataCurta(r.dataRecebimento)}
                  </p>
                  {r.diasSemFaturamento > 0 && (
                    <p className="mt-1 flex items-center gap-1 text-xs font-medium text-amber-700">
                      <AlertTriangle className="size-3.5" /> {r.diasSemFaturamento} {r.diasSemFaturamento === 1 ? 'dia do período está' : 'dias do período estão'} sem faturamento: a taxa pode estar errada
                    </p>
                  )}
                </div>
                <div className="text-right">
                  <p className="font-semibold text-red-700 tabular-nums">{formatBRL(r.taxa)}</p>
                  {r.percentualTaxa != null && <p className="text-xs text-stone-500">{String(r.percentualTaxa).replace('.', ',')}% de taxa</p>}
                </div>
                {r.editavel && <IconButton label="Editar repasse" onClick={() => setForm({ repasse: r })}><Pencil className="size-4" /></IconButton>}
              </div>
            ))}
          </Card>
        </>
      )}
      {form && <RepasseForm key={form.repasse?.id ?? 'novo'} repasse={form.repasse} sugestaoInicio={sugestaoInicio} onClose={() => setForm(null)} />}
    </>
  )
}

function RepasseForm({ repasse, sugestaoInicio, onClose }: { repasse?: Repasse; sugestaoInicio: (p: Plataforma) => string | undefined; onClose: () => void }) {
  const qc = useQueryClient()
  const toast = useToast()
  const confirmar = useConfirm()
  const hoje = hojeISO()
  const [plataforma, setPlataforma] = useState<Plataforma>(repasse?.plataforma ?? 'IFOOD')
  const inicioSugerido = (p: Plataforma) => {
    const s = sugestaoInicio(p)
    return s && s <= hoje ? s : addDays(hoje, -7)
  }
  const [inicio, setInicio] = useState(repasse?.inicio ?? inicioSugerido('IFOOD'))
  const [fim, setFim] = useState(repasse?.fim ?? addDays(hoje, -1))
  const [valor, setValor] = useState<number | null>(repasse?.valorRecebido ?? null)
  const [recebimento, setRecebimento] = useState(repasse?.dataRecebimento ?? hoje)
  const [obs, setObs] = useState(repasse?.observacao ?? '')

  const salvar = useMutation({
    mutationFn: () => {
      const body = { plataforma, inicio, fim, valorRecebido: valor, dataRecebimento: recebimento, observacao: obs.trim() || null }
      return repasse ? api.put<Repasse>(`/faturamento/repasses/${repasse.id}`, body) : api.post<Repasse>('/faturamento/repasses', body)
    },
    onSuccess: (r) => { toast.ok(`Repasse salvo · taxa ${formatBRL(r.taxa)}`); invalidarOperacional(qc); onClose() },
  })
  const excluir = useMutation({
    mutationFn: () => api.delete(`/faturamento/repasses/${repasse!.id}`),
    onSuccess: () => { toast.ok('Repasse excluído'); invalidarOperacional(qc); onClose() },
    onError: toast.erro,
  })

  async function remover() {
    if (await confirmar({ titulo: 'Excluir repasse?', mensagem: 'A taxa deste período sai do dashboard.', confirmar: 'Excluir', perigo: true })) excluir.mutate()
  }

  return (
    <Sheet open onClose={onClose} title={repasse ? 'Editar repasse' : 'Lançar repasse'}
      description="Use as datas de vendas que o extrato da plataforma diz que foram pagas."
      footer={<>
        {repasse && <Button variant="secondary" icon={<Trash2 className="size-4 text-red-600" />} loading={excluir.isPending} onClick={remover}>Excluir</Button>}
        <Button className="flex-1" size="lg" loading={salvar.isPending} disabled={!valor || !inicio || !fim || fim < inicio} onClick={() => salvar.mutate()}>Salvar</Button>
      </>}>
      <div className="flex flex-col gap-4">
        <Field label="Plataforma" required>
          <Segmented<Plataforma> full value={plataforma}
            onChange={(p) => { setPlataforma(p); if (!repasse) setInicio(inicioSugerido(p)) }}
            options={PLATAFORMAS.map((p) => ({ value: p.canal, label: p.rotulo }))} />
        </Field>
        <div className="grid grid-cols-2 gap-3">
          <Field label="Vendas de" required><Input type="date" value={inicio} max={hoje} onChange={(e) => setInicio(e.target.value)} /></Field>
          <Field label="Até" required error={fim < inicio && 'Antes do início'}><Input type="date" value={fim} min={inicio} max={hoje} onChange={(e) => setFim(e.target.value)} /></Field>
        </div>
        <div className="grid grid-cols-2 gap-3">
          <Field label="Valor recebido" required><MoneyInput value={valor} onChange={setValor} /></Field>
          <Field label="Caiu na conta em"><Input type="date" value={recebimento} max={hoje} onChange={(e) => setRecebimento(e.target.value)} /></Field>
        </div>
        <Field label="Observação"><Textarea value={obs} onChange={(e) => setObs(e.target.value)} maxLength={500} placeholder="Ex.: repasse semanal, ajuste de cancelamento" /></Field>
        <ErrorBox error={salvar.error} />
      </div>
    </Sheet>
  )
}
