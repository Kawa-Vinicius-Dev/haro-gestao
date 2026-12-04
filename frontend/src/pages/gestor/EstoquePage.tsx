import { useState } from 'react'
import { Link } from 'react-router'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { AlertTriangle, CalendarDays, ClipboardCheck, History, Package, Pencil, Plus, Search, ShoppingCart, Trash2 } from 'lucide-react'
import { api } from '@/api/client'
import type { ContagemResumo, ItemEstoque } from '@/api/types'
import { useToast } from '@/components/toast'
import { useConfirm } from '@/components/confirm'
import { DecimalInput, MoneyInput } from '@/components/inputs'
import { Badge, Button, Card, EmptyState, ErrorBox, Field, IconButton, Input, ListSkeleton, PageHeader, Segmented, Sheet, Stat, Switch, cx } from '@/components/ui'
import { addDays, formatBRL, formatDataHora, formatNum, hojeISO } from '@/lib/format'
import { formatarDecimal, parseDecimal } from '@/lib/mask'

export function EstoquePage() {
  const [aba, setAba] = useState<'itens' | 'historico'>('itens')
  return (
    <div>
      <PageHeader title="Estoque" subtitle="Itens, quantidades atuais e histórico de contagens." />
      <div className="mb-5 grid grid-cols-2 gap-3 sm:grid-cols-3">
        <AcaoGrande to="/gestor/estoque/contagem/DIARIA" icon={<ClipboardCheck className="size-5" />} titulo="Contagem diária" texto="Itens do dia a dia" destaque />
        <AcaoGrande to="/gestor/estoque/contagem/SEMANAL" icon={<CalendarDays className="size-5" />} titulo="Contagem semanal" texto="Todos os itens" />
        <AcaoGrande to="/gestor/estoque/compras" icon={<ShoppingCart className="size-5" />} titulo="Lista de compras" texto="O que está abaixo do mínimo" className="col-span-2 sm:col-span-1" />
      </div>
      <div className="mb-4">
        <Segmented value={aba} onChange={setAba} options={[{ value: 'itens', label: 'Itens' }, { value: 'historico', label: 'Histórico' }]} />
      </div>
      {aba === 'itens' ? <Itens /> : <Historico />}
    </div>
  )
}

function AcaoGrande({ to, icon, titulo, texto, destaque, className }: { to: string; icon: React.ReactNode; titulo: string; texto: string; destaque?: boolean; className?: string }) {
  return (
    <Link to={to} className={cx(
      'flex items-center gap-3 rounded-2xl p-4 transition active:scale-[0.99]',
      destaque ? 'bg-brand-600 text-white shadow-sm hover:bg-brand-700' : 'bg-white ring-1 ring-stone-200 hover:ring-stone-300',
      className,
    )}>
      <span className={cx('flex size-10 shrink-0 items-center justify-center rounded-xl', destaque ? 'bg-white/15' : 'bg-stone-100 text-stone-600')}>{icon}</span>
      <span className="min-w-0">
        <span className="block font-semibold leading-tight">{titulo}</span>
        <span className={cx('block truncate text-xs', destaque ? 'text-white/80' : 'text-stone-500')}>{texto}</span>
      </span>
    </Link>
  )
}

function Itens() {
  const qc = useQueryClient()
  const toast = useToast()
  const confirmar = useConfirm()
  const [busca, setBusca] = useState('')
  const [soAbaixo, setSoAbaixo] = useState(false)
  const [form, setForm] = useState<{ aberto: boolean; item?: ItemEstoque }>({ aberto: false })
  const q = useQuery({ queryKey: ['estoque', 'itens'], queryFn: () => api.get<ItemEstoque[]>('/estoque/itens') })
  const excluir = useMutation({
    mutationFn: (id: number) => api.delete(`/estoque/itens/${id}`),
    onSuccess: () => { toast.ok('Item removido'); qc.invalidateQueries({ queryKey: ['estoque'] }); qc.invalidateQueries({ queryKey: ['resumo-gestor'] }) },
    onError: toast.erro,
  })

  const todos = q.data ?? []
  const itens = todos.filter((i) => i.nome.toLowerCase().includes(busca.toLowerCase()) && (!soAbaixo || i.abaixoDoMinimo))
  const valorTotal = todos.reduce((s, i) => s + (i.valorEmEstoque ?? 0), 0)
  const abaixo = todos.filter((i) => i.abaixoDoMinimo).length

  async function remover(i: ItemEstoque) {
    if (await confirmar({ titulo: `Remover ${i.nome}?`, mensagem: 'O item sai das próximas contagens. O histórico das contagens antigas é mantido.', confirmar: 'Remover', perigo: true })) {
      excluir.mutate(i.id)
    }
  }

  return (
    <>
      {todos.length > 0 && (
        <div className="mb-4 grid grid-cols-3 gap-3">
          <Stat label="Itens" value={todos.length} />
          <Stat label="Abaixo do mínimo" value={abaixo} tone={abaixo ? 'warn' : 'good'} />
          <Stat label="Valor em estoque" value={formatBRL(valorTotal)} />
        </div>
      )}
      <div className="mb-3 flex flex-wrap items-center gap-2">
        <div className="relative min-w-48 flex-1">
          <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-stone-400" />
          <Input className="pl-9" type="search" placeholder="Buscar item" value={busca} onChange={(e) => setBusca(e.target.value)} />
        </div>
        <Button variant={soAbaixo ? 'dark' : 'secondary'} icon={<AlertTriangle className="size-4" />} onClick={() => setSoAbaixo((v) => !v)} aria-pressed={soAbaixo}>
          Abaixo do mínimo
        </Button>
        <Button icon={<Plus className="size-4" />} onClick={() => setForm({ aberto: true })}>Novo item</Button>
      </div>
      {q.isPending ? <ListSkeleton rows={6} /> : q.error ? <ErrorBox error={q.error} onRetry={() => q.refetch()} /> : todos.length === 0 ? (
        <EmptyState icon={<Package className="size-6" />} title="Nenhum item cadastrado"
          action={<Button onClick={() => setForm({ aberto: true })} icon={<Plus className="size-4" />}>Cadastrar o primeiro item</Button>}>
          Cadastre os itens da loja com unidade e estoque mínimo. Marque os que entram na contagem diária.
        </EmptyState>
      ) : itens.length === 0 ? (
        <EmptyState title="Nenhum item encontrado" />
      ) : (
        <Card padded={false} className="divide-y divide-stone-100">
          {itens.map((i) => (
            <div key={i.id} className="flex items-center gap-3 px-4 py-3">
              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-2">
                  <p className="truncate font-medium">{i.nome}</p>
                  {i.contagemDiaria && <Badge className="bg-sky-50 text-sky-700 ring-sky-200">diário</Badge>}
                </div>
                <p className="truncate text-xs text-stone-500">
                  mín. {formatNum(i.estoqueMinimo)} {i.unidade}
                  {i.custoUnitario != null && ` · ${formatBRL(i.custoUnitario)}/${i.unidade}`}
                  {i.quantidadeAtualizadaEm && ` · ${formatDataHora(i.quantidadeAtualizadaEm)}`}
                </p>
              </div>
              <div className={cx('text-right tabular-nums', i.abaixoDoMinimo ? 'text-red-700' : 'text-stone-900')}>
                <p className="flex items-center justify-end gap-1 font-semibold whitespace-nowrap">
                  {i.abaixoDoMinimo && <AlertTriangle className="size-4" />}
                  {i.quantidadeAtual == null ? <span className="text-stone-400">sem contagem</span> : `${formatNum(i.quantidadeAtual)} ${i.unidade}`}
                </p>
                {i.valorEmEstoque != null && <p className="text-xs text-stone-500">{formatBRL(i.valorEmEstoque)}</p>}
              </div>
              <div className="flex shrink-0">
                <IconButton label={`Editar ${i.nome}`} onClick={() => setForm({ aberto: true, item: i })}><Pencil className="size-4" /></IconButton>
                <IconButton label={`Remover ${i.nome}`} tone="danger" onClick={() => remover(i)}><Trash2 className="size-4" /></IconButton>
              </div>
            </div>
          ))}
        </Card>
      )}
      {form.aberto && <ItemForm key={form.item?.id ?? 'novo'} item={form.item} onClose={() => setForm({ aberto: false })} />}
    </>
  )
}

const UNIDADES = ['kg', 'g', 'un', 'L', 'ml', 'pct', 'cx', 'fardo']

function ItemForm({ item, onClose }: { item?: ItemEstoque; onClose: () => void }) {
  const qc = useQueryClient()
  const toast = useToast()
  const [nome, setNome] = useState(item?.nome ?? '')
  const [unidade, setUnidade] = useState(item?.unidade ?? 'kg')
  const [minimo, setMinimo] = useState(formatarDecimal(item?.estoqueMinimo))
  const [custo, setCusto] = useState<number | null>(item?.custoUnitario ?? null)
  const [diaria, setDiaria] = useState(item?.contagemDiaria ?? false)
  const [tentou, setTentou] = useState(false)
  const erros = {
    nome: nome.trim() === '' && 'Informe o nome do item',
    unidade: unidade.trim() === '' && 'Informe a unidade',
  }
  const salvar = useMutation({
    mutationFn: () => {
      const body = { nome: nome.trim(), unidade: unidade.trim(), estoqueMinimo: parseDecimal(minimo) ?? 0, custoUnitario: custo, contagemDiaria: diaria }
      return item ? api.put(`/estoque/itens/${item.id}`, body) : api.post('/estoque/itens', body)
    },
    onSuccess: () => { toast.ok(item ? 'Item atualizado' : 'Item cadastrado'); qc.invalidateQueries({ queryKey: ['estoque'] }); qc.invalidateQueries({ queryKey: ['resumo-gestor'] }); onClose() },
  })
  function enviar() {
    setTentou(true)
    if (!erros.nome && !erros.unidade) salvar.mutate()
  }
  return (
    <Sheet open onClose={onClose} title={item ? 'Editar item' : 'Novo item'}
      footer={<Button className="flex-1" size="lg" loading={salvar.isPending} onClick={enviar}>{item ? 'Salvar alterações' : 'Cadastrar item'}</Button>}>
      <form className="flex flex-col gap-4" onSubmit={(e) => { e.preventDefault(); enviar() }}>
        <Field label="Nome" required error={tentou && erros.nome}><Input value={nome} onChange={(e) => setNome(e.target.value)} placeholder="Ex.: Salmão" maxLength={120} autoFocus /></Field>
        <Field label="Unidade" required error={tentou && erros.unidade}>
          <div className="flex flex-wrap gap-1.5">
            {UNIDADES.map((u) => (
              <button key={u} type="button" onClick={() => setUnidade(u)} aria-pressed={unidade === u}
                className={cx('h-9 min-w-11 rounded-lg px-3 text-sm font-medium ring-1 transition', unidade === u ? 'bg-stone-900 text-white ring-stone-900' : 'bg-white text-stone-700 ring-stone-200 hover:ring-stone-300')}>
                {u}
              </button>
            ))}
            <Input className="h-9 w-24" placeholder="outra" value={UNIDADES.includes(unidade) ? '' : unidade} onChange={(e) => setUnidade(e.target.value)} maxLength={10} aria-label="Outra unidade" />
          </div>
        </Field>
        <div className="grid grid-cols-2 gap-3">
          <Field label="Estoque mínimo" hint="Abaixo disso entra na lista de compras.">
            <DecimalInput value={minimo} onChange={setMinimo} unidade={unidade} placeholder="0" />
          </Field>
          <Field label="Custo por unidade" hint="Opcional.">
            <MoneyInput value={custo} onChange={setCusto} />
          </Field>
        </div>
        <div className="rounded-xl bg-stone-50 px-3 py-2 ring-1 ring-stone-200/70">
          <Switch checked={diaria} onChange={setDiaria} label="Entra na contagem diária" description="Todos os itens já entram na contagem semanal." />
        </div>
        <ErrorBox error={salvar.error} />
      </form>
    </Sheet>
  )
}

function Historico() {
  const fim = hojeISO()
  const inicio = addDays(fim, -60)
  const [tipo, setTipo] = useState<'TODAS' | 'DIARIA' | 'SEMANAL'>('TODAS')
  const q = useQuery({ queryKey: ['estoque', 'contagens', inicio], queryFn: () => api.get<ContagemResumo[]>('/estoque/contagens', { inicio, fim }) })
  if (q.isPending) return <ListSkeleton />
  if (q.error) return <ErrorBox error={q.error} onRetry={() => q.refetch()} />
  const lista = q.data.filter((c) => tipo === 'TODAS' || c.tipo === tipo)
  return (
    <>
      <div className="mb-3 flex items-center justify-between gap-2">
        <p className="text-sm text-stone-500">Últimos 60 dias</p>
        <Segmented size="sm" value={tipo} onChange={setTipo} options={[{ value: 'TODAS', label: 'Todas' }, { value: 'DIARIA', label: 'Diárias' }, { value: 'SEMANAL', label: 'Semanais' }]} />
      </div>
      {lista.length === 0 ? <EmptyState icon={<History className="size-6" />} title="Nenhuma contagem no período" /> : (
        <Card padded={false} className="divide-y divide-stone-100">
          {lista.map((c) => (
            <Link key={c.id} to={`/gestor/estoque/contagens/${c.id}`} className="flex items-center gap-3 px-4 py-3 transition hover:bg-stone-50">
              <Badge className={c.tipo === 'DIARIA' ? 'bg-sky-50 text-sky-700 ring-sky-200' : 'bg-violet-50 text-violet-700 ring-violet-200'}>
                {c.tipo === 'DIARIA' ? 'Diária' : 'Semanal'}
              </Badge>
              <div className="min-w-0 flex-1">
                <p className="font-medium">{formatDataHora(c.realizadaEm)}</p>
                <p className="truncate text-xs text-stone-500">por {c.responsavel} · {c.totalItens} itens</p>
              </div>
              {c.itensAbaixoDoMinimo > 0 && <Badge className="bg-red-50 text-red-700 ring-red-200">{c.itensAbaixoDoMinimo} abaixo</Badge>}
              <span className="hidden text-sm font-semibold tabular-nums sm:block">{formatBRL(c.valorTotal)}</span>
            </Link>
          ))}
        </Card>
      )}
    </>
  )
}
