import { useState } from 'react'
import { Link } from 'react-router'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { AlertTriangle, ClipboardCheck, History, Pencil, Plus, Search, ShoppingCart, Trash2 } from 'lucide-react'
import { api } from '@/api/client'
import type { ContagemResumo, ItemEstoque } from '@/api/types'
import { useToast } from '@/components/toast'
import { Badge, Button, Card, EmptyState, ErrorBox, Field, Input, PageHeader, Segmented, Sheet, Spinner, cx } from '@/components/ui'
import { addDays, formatBRL, formatDataHora, formatNum, hojeISO } from '@/lib/format'

export function EstoquePage() {
  const [aba, setAba] = useState<'itens' | 'historico'>('itens')
  return (
    <div>
      <PageHeader title="Estoque"
        actions={<>
          <Link to="/gestor/estoque/contagem/DIARIA"><Button icon={<ClipboardCheck className="size-4" />}>Contagem diária</Button></Link>
          <Link to="/gestor/estoque/contagem/SEMANAL"><Button variant="secondary" icon={<ClipboardCheck className="size-4" />}>Contagem semanal</Button></Link>
          <Link to="/gestor/estoque/compras"><Button variant="ghost" icon={<ShoppingCart className="size-4" />}>Compras</Button></Link>
        </>} />
      <div className="mb-4">
        <Segmented value={aba} onChange={setAba} options={[{ value: 'itens', label: 'Itens' }, { value: 'historico', label: 'Histórico de contagens' }]} />
      </div>
      {aba === 'itens' ? <Itens /> : <Historico />}
    </div>
  )
}

function Itens() {
  const qc = useQueryClient()
  const toast = useToast()
  const [busca, setBusca] = useState('')
  const [form, setForm] = useState<{ aberto: boolean; item?: ItemEstoque }>({ aberto: false })
  const q = useQuery({ queryKey: ['estoque', 'itens'], queryFn: () => api.get<ItemEstoque[]>('/estoque/itens') })
  const excluir = useMutation({
    mutationFn: (id: number) => api.delete(`/estoque/itens/${id}`),
    onSuccess: () => { toast.ok('Item removido'); qc.invalidateQueries({ queryKey: ['estoque'] }) },
    onError: toast.erro,
  })

  const itens = (q.data ?? []).filter((i) => i.nome.toLowerCase().includes(busca.toLowerCase()))
  const valorTotal = itens.reduce((s, i) => s + (i.valorEmEstoque ?? 0), 0)

  return (
    <>
      <div className="mb-3 flex flex-wrap items-center gap-2">
        <div className="relative min-w-0 flex-1">
          <Search className="pointer-events-none absolute left-3 top-3 size-5 text-stone-400" />
          <Input className="pl-10" placeholder="Buscar item" value={busca} onChange={(e) => setBusca(e.target.value)} />
        </div>
        <Button icon={<Plus className="size-4" />} onClick={() => setForm({ aberto: true })}>Novo item</Button>
      </div>
      {q.isPending ? <Spinner /> : q.error ? <ErrorBox error={q.error} /> : itens.length === 0 ? (
        <EmptyState title="Nenhum item cadastrado">Cadastre os itens da loja com unidade e estoque mínimo.</EmptyState>
      ) : (
        <>
          <p className="mb-2 text-sm text-stone-500">{itens.length} itens · valor em estoque {formatBRL(valorTotal)}</p>
          <Card className="divide-y divide-stone-100 p-0 sm:p-0">
            {itens.map((i) => (
              <div key={i.id} className="flex items-center gap-3 px-4 py-3">
                <div className="min-w-0 flex-1">
                  <div className="flex items-center gap-2">
                    <p className="truncate font-medium">{i.nome}</p>
                    {i.contagemDiaria && <Badge className="bg-sky-50 text-sky-700 ring-sky-200">diário</Badge>}
                  </div>
                  <p className="text-xs text-stone-500">
                    mínimo {formatNum(i.estoqueMinimo)} {i.unidade}
                    {i.custoUnitario != null && ` · ${formatBRL(i.custoUnitario)}/${i.unidade}`}
                    {i.quantidadeAtualizadaEm && ` · contado ${formatDataHora(i.quantidadeAtualizadaEm)}`}
                  </p>
                </div>
                <div className={cx('text-right tabular-nums', i.abaixoDoMinimo ? 'text-red-700' : 'text-stone-900')}>
                  <p className="flex items-center justify-end gap-1 font-semibold">
                    {i.abaixoDoMinimo && <AlertTriangle className="size-4" />}
                    {i.quantidadeAtual == null ? '—' : `${formatNum(i.quantidadeAtual)} ${i.unidade}`}
                  </p>
                  {i.valorEmEstoque != null && <p className="text-xs text-stone-500">{formatBRL(i.valorEmEstoque)}</p>}
                </div>
                <div className="flex shrink-0">
                  <button className="rounded-lg p-2 text-stone-500 hover:bg-stone-100" aria-label={`Editar ${i.nome}`} onClick={() => setForm({ aberto: true, item: i })}><Pencil className="size-4" /></button>
                  <button className="rounded-lg p-2 text-red-600 hover:bg-red-50" aria-label={`Excluir ${i.nome}`}
                    onClick={() => window.confirm(`Remover ${i.nome}? O histórico de contagens é mantido.`) && excluir.mutate(i.id)}><Trash2 className="size-4" /></button>
                </div>
              </div>
            ))}
          </Card>
        </>
      )}
      {form.aberto && <ItemForm key={form.item?.id ?? 'novo'} item={form.item} onClose={() => setForm({ aberto: false })} />}
    </>
  )
}

function ItemForm({ item, onClose }: { item?: ItemEstoque; onClose: () => void }) {
  const qc = useQueryClient()
  const toast = useToast()
  const [nome, setNome] = useState(item?.nome ?? '')
  const [unidade, setUnidade] = useState(item?.unidade ?? 'kg')
  const [minimo, setMinimo] = useState(item ? String(item.estoqueMinimo) : '')
  const [custo, setCusto] = useState(item?.custoUnitario != null ? String(item.custoUnitario) : '')
  const [diaria, setDiaria] = useState(item?.contagemDiaria ?? false)
  const n = (s: string) => (s.trim() === '' ? null : Number(s.replace(',', '.')))
  const salvar = useMutation({
    mutationFn: () => {
      const body = { nome, unidade, estoqueMinimo: n(minimo) ?? 0, custoUnitario: n(custo), contagemDiaria: diaria }
      return item ? api.put(`/estoque/itens/${item.id}`, body) : api.post('/estoque/itens', body)
    },
    onSuccess: () => { toast.ok('Item salvo'); qc.invalidateQueries({ queryKey: ['estoque'] }); onClose() },
  })
  return (
    <Sheet open onClose={onClose} title={item ? 'Editar item' : 'Novo item'}
      footer={<Button className="flex-1" size="lg" loading={salvar.isPending} disabled={!nome || !unidade} onClick={() => salvar.mutate()}>Salvar</Button>}>
      <div className="flex flex-col gap-4">
        <Field label="Nome"><Input value={nome} onChange={(e) => setNome(e.target.value)} placeholder="Ex.: Salmão" autoFocus /></Field>
        <div className="grid grid-cols-2 gap-3">
          <Field label="Unidade" hint="kg, un, L, pct, cx…"><Input value={unidade} onChange={(e) => setUnidade(e.target.value)} list="unidades" /></Field>
          <Field label="Estoque mínimo"><Input inputMode="decimal" value={minimo} onChange={(e) => setMinimo(e.target.value)} /></Field>
        </div>
        <datalist id="unidades">{['kg', 'g', 'un', 'L', 'ml', 'pct', 'cx', 'fardo'].map((u) => <option key={u} value={u} />)}</datalist>
        <Field label="Custo por unidade (R$)" hint="Opcional. Usado para valor em estoque e custo da lista de compras.">
          <Input inputMode="decimal" value={custo} onChange={(e) => setCusto(e.target.value)} />
        </Field>
        <label className="flex items-center gap-3 rounded-xl bg-stone-50 px-4 py-3">
          <input type="checkbox" className="size-5 accent-brand-600" checked={diaria} onChange={(e) => setDiaria(e.target.checked)} />
          <span className="text-sm"><b>Entra na contagem diária</b><br /><span className="text-stone-500">Todos os itens já entram na semanal.</span></span>
        </label>
        <ErrorBox error={salvar.error} />
      </div>
    </Sheet>
  )
}

function Historico() {
  const fim = hojeISO()
  const inicio = addDays(fim, -60)
  const q = useQuery({ queryKey: ['estoque', 'contagens', inicio], queryFn: () => api.get<ContagemResumo[]>('/estoque/contagens', { inicio, fim }) })
  if (q.isPending) return <Spinner />
  if (q.error) return <ErrorBox error={q.error} />
  if (q.data.length === 0) return <EmptyState icon={<History className="size-7" />} title="Nenhuma contagem nos últimos 60 dias" />
  return (
    <Card className="divide-y divide-stone-100 p-0 sm:p-0">
      {q.data.map((c) => (
        <Link key={c.id} to={`/gestor/estoque/contagens/${c.id}`} className="flex items-center gap-3 px-4 py-3 hover:bg-stone-50">
          <Badge className={c.tipo === 'DIARIA' ? 'bg-sky-50 text-sky-700 ring-sky-200' : 'bg-violet-50 text-violet-700 ring-violet-200'}>
            {c.tipo === 'DIARIA' ? 'Diária' : 'Semanal'}
          </Badge>
          <div className="min-w-0 flex-1">
            <p className="font-medium">{formatDataHora(c.realizadaEm)}</p>
            <p className="text-xs text-stone-500">por {c.responsavel} · {c.totalItens} itens</p>
          </div>
          {c.itensAbaixoDoMinimo > 0 && <span className="text-xs font-medium text-red-700">{c.itensAbaixoDoMinimo} abaixo</span>}
          <span className="text-sm font-semibold tabular-nums">{formatBRL(c.valorTotal)}</span>
        </Link>
      ))}
    </Card>
  )
}
