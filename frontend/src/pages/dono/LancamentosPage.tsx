import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ArrowDownCircle, ArrowUpCircle, Banknote, Pencil, Plus, Trash2 } from 'lucide-react'
import { api } from '@/api/client'
import type { Lancamento, Page, TipoLancamento } from '@/api/types'
import { PeriodoPicker, periodoDe } from '@/components/PeriodoPicker'
import { useToast } from '@/components/toast'
import { Button, Card, EmptyState, ErrorBox, Field, IconButton, Input, ListSkeleton, PageHeader, Segmented, Sheet, Stat, cx } from '@/components/ui'
import { MoneyInput } from '@/components/inputs'
import { useConfirm } from '@/components/confirm'
import { formatBRL, formatDataCurta, hojeISO } from '@/lib/format'

/** Sugestões iniciais; as categorias já usadas pela loja vêm da API e aparecem primeiro. */
const SUGESTOES: Record<TipoLancamento, string[]> = {
  // Vendas da loja vêm do faturamento diário do gerente; aqui só o que não passa pelo caixa.
  RECEITA: ['Eventos', 'Rendimentos', 'Reembolsos', 'Outros'],
  DESPESA: ['Fornecedores', 'Peixes', 'Embalagens', 'Aluguel', 'Energia', 'Água', 'Gás', 'Salários', 'Impostos', 'Manutenção', 'Marketing', 'Outros'],
}

export function LancamentosPage() {
  const qc = useQueryClient()
  const toast = useToast()
  const [periodo, setPeriodo] = useState(() => periodoDe('mes'))
  const [pagina, setPagina] = useState(0)
  const [form, setForm] = useState<{ aberto: boolean; l?: Lancamento; tipo?: TipoLancamento }>({ aberto: false })
  const [tipoFiltro, setTipoFiltro] = useState<'TODOS' | TipoLancamento>('TODOS')
  const confirmar = useConfirm()
  const q = useQuery({
    queryKey: ['lancamentos', periodo.inicio, periodo.fim, pagina],
    queryFn: () => api.get<Page<Lancamento>>('/financeiro/lancamentos', { inicio: periodo.inicio, fim: periodo.fim, page: pagina, size: 50 }),
  })
  const excluir = useMutation({
    mutationFn: (id: number) => api.delete(`/financeiro/lancamentos/${id}`),
    onSuccess: () => { toast.ok('Lançamento excluído'); qc.invalidateQueries({ queryKey: ['lancamentos'] }); qc.invalidateQueries({ queryKey: ['dashboard'] }) },
    onError: toast.erro,
  })

  async function remover(l: Lancamento) {
    if (await confirmar({ titulo: 'Excluir lançamento?', mensagem: `${l.categoria} · ${formatBRL(l.valor)} em ${formatDataCurta(l.data)}.`, confirmar: 'Excluir', perigo: true })) {
      excluir.mutate(l.id)
    }
  }

  const itens = (q.data?.content ?? []).filter((l) => tipoFiltro === 'TODOS' || l.tipo === tipoFiltro)
  const receitas = q.data?.content.filter((l) => l.tipo === 'RECEITA').reduce((s, l) => s + l.valor, 0) ?? 0
  const despesas = q.data?.content.filter((l) => l.tipo === 'DESPESA').reduce((s, l) => s + l.valor, 0) ?? 0

  return (
    <div className="mx-auto max-w-3xl">
      <PageHeader title="Receitas e despesas" subtitle="O custo com motoboys entra sozinho no dashboard; não precisa lançar."
        actions={<>
          <Button variant="secondary" icon={<ArrowUpCircle className="size-4 text-emerald-600" />} onClick={() => setForm({ aberto: true, tipo: 'RECEITA' })}>Receita</Button>
          <Button icon={<Plus className="size-4" />} onClick={() => setForm({ aberto: true, tipo: 'DESPESA' })}>Despesa</Button>
        </>} />
      <div className="mb-4"><PeriodoPicker value={periodo} onChange={(p) => { setPeriodo(p); setPagina(0) }} /></div>
      {q.data && q.data.content.length > 0 && (
        <div className="mb-4 grid grid-cols-2 gap-3">
          <Stat label="Receitas lançadas" value={formatBRL(receitas)} tone="good" icon={<ArrowUpCircle className="size-4" />} hint={q.data.totalPages > 1 ? 'nesta página' : undefined} />
          <Stat label="Despesas lançadas" value={formatBRL(despesas)} tone="bad" icon={<ArrowDownCircle className="size-4" />} hint={q.data.totalPages > 1 ? 'nesta página' : undefined} />
        </div>
      )}
      {q.data && q.data.content.length > 0 && (
        <div className="mb-3"><Segmented size="sm" value={tipoFiltro} onChange={setTipoFiltro} options={[{ value: 'TODOS', label: 'Todos' }, { value: 'RECEITA', label: 'Receitas' }, { value: 'DESPESA', label: 'Despesas' }]} /></div>
      )}
      {q.isPending ? <ListSkeleton /> : q.error ? <ErrorBox error={q.error} onRetry={() => q.refetch()} /> : itens.length === 0 ? (
        <EmptyState icon={<Banknote className="size-6" />} title="Nenhum lançamento no período"
          action={<Button variant="secondary" icon={<Plus className="size-4" />} onClick={() => setForm({ aberto: true, tipo: 'DESPESA' })}>Lançar despesa</Button>}>
          Lance aqui vendas, compras com fornecedores, contas e outras despesas.
        </EmptyState>
      ) : (
        <>
          <Card padded={false} className="divide-y divide-stone-100">
            {itens.map((l) => (
              <div key={l.id} className="flex items-center gap-3 px-4 py-3">
                <span className={cx('flex size-9 shrink-0 items-center justify-center rounded-full', l.tipo === 'RECEITA' ? 'bg-emerald-50 text-emerald-600' : 'bg-red-50 text-red-600')}>
                  {l.tipo === 'RECEITA' ? <ArrowUpCircle className="size-4" /> : <ArrowDownCircle className="size-4" />}
                </span>
                <div className="min-w-0 flex-1">
                  <p className="truncate font-medium">{l.categoria}</p>
                  <p className="truncate text-xs text-stone-500">{formatDataCurta(l.data)}{l.descricao && ` · ${l.descricao}`}</p>
                </div>
                <span className={cx('font-semibold whitespace-nowrap tabular-nums', l.tipo === 'RECEITA' ? 'text-emerald-700' : 'text-stone-900')}>
                  {l.tipo === 'RECEITA' ? '+' : '−'} {formatBRL(l.valor)}
                </span>
                <div className="flex shrink-0">
                  <IconButton label="Editar" onClick={() => setForm({ aberto: true, l })}><Pencil className="size-4" /></IconButton>
                  <IconButton label="Excluir" tone="danger" onClick={() => remover(l)}><Trash2 className="size-4" /></IconButton>
                </div>
              </div>
            ))}
          </Card>
          {q.data.totalPages > 1 && (
            <div className="mt-3 flex items-center justify-center gap-2">
              <Button variant="secondary" size="sm" disabled={pagina === 0} onClick={() => setPagina(pagina - 1)}>Anterior</Button>
              <span className="text-sm text-stone-500">{pagina + 1} de {q.data.totalPages}</span>
              <Button variant="secondary" size="sm" disabled={pagina + 1 >= q.data.totalPages} onClick={() => setPagina(pagina + 1)}>Próxima</Button>
            </div>
          )}
        </>
      )}
      {form.aberto && <LancamentoForm key={form.l?.id ?? `novo-${form.tipo}`} lancamento={form.l} tipoInicial={form.tipo} onClose={() => setForm({ aberto: false })} />}
    </div>
  )
}

function LancamentoForm({ lancamento, tipoInicial, onClose }: { lancamento?: Lancamento; tipoInicial?: TipoLancamento; onClose: () => void }) {
  const qc = useQueryClient()
  const toast = useToast()
  const [tipo, setTipo] = useState<TipoLancamento>(lancamento?.tipo ?? tipoInicial ?? 'DESPESA')
  const [categoria, setCategoria] = useState(lancamento?.categoria ?? '')
  const [descricao, setDescricao] = useState(lancamento?.descricao ?? '')
  const [valor, setValor] = useState<number | null>(lancamento?.valor ?? null)
  const [data, setData] = useState(lancamento?.data ?? hojeISO())
  const usadas = useQuery({ queryKey: ['categorias', tipo], queryFn: () => api.get<string[]>('/financeiro/categorias', { tipo }), staleTime: 300_000 })
  const opcoes = [...new Set([...(usadas.data ?? []), ...SUGESTOES[tipo]])]
  const salvar = useMutation({
    mutationFn: () => {
      const body = { tipo, categoria: categoria.trim(), descricao: descricao.trim() || null, valor, data }
      return lancamento ? api.put(`/financeiro/lancamentos/${lancamento.id}`, body) : api.post('/financeiro/lancamentos', body)
    },
    onSuccess: () => {
      toast.ok('Lançamento salvo')
      qc.invalidateQueries({ queryKey: ['lancamentos'] })
      qc.invalidateQueries({ queryKey: ['dashboard'] })
      qc.invalidateQueries({ queryKey: ['categorias'] })
      onClose()
    },
  })
  return (
    <Sheet open onClose={onClose} title={lancamento ? 'Editar lançamento' : 'Novo lançamento'}
      footer={<Button className="flex-1" size="lg" loading={salvar.isPending} disabled={!categoria.trim() || !valor || !data} onClick={() => salvar.mutate()}>Salvar</Button>}>
      <div className="flex flex-col gap-4">
        <Segmented full value={tipo} onChange={(t) => { setTipo(t); setCategoria('') }} options={[{ value: 'DESPESA', label: 'Despesa' }, { value: 'RECEITA', label: 'Receita' }]} />
        {tipo === 'RECEITA' && (
          <p className="rounded-xl bg-brand-50 px-3 py-2 text-sm text-brand-900">
            As vendas da loja já entram pelo <b>faturamento diário</b> do gerente. Lance aqui só outras receitas, para não contar em dobro.
          </p>
        )}
        <Field label="Valor" required>
          <MoneyInput value={valor} onChange={setValor} inputClassName="h-14 text-xl font-semibold" autoFocus={!lancamento} />
        </Field>
        <Field label="Categoria" required>
          <div>
            <div className="mb-2 flex flex-wrap gap-1.5">
              {opcoes.slice(0, 10).map((c) => (
                <button key={c} type="button" onClick={() => setCategoria(c)} aria-pressed={categoria === c}
                  className={cx('rounded-full px-3 py-1 text-sm ring-1 transition', categoria === c ? 'bg-stone-900 text-white ring-stone-900' : 'bg-white text-stone-700 ring-stone-200 hover:ring-stone-300')}>
                  {c}
                </button>
              ))}
            </div>
            <Input list="categorias" value={categoria} onChange={(e) => setCategoria(e.target.value)} placeholder="Ou digite outra" maxLength={60} />
            <datalist id="categorias">{opcoes.map((c) => <option key={c} value={c} />)}</datalist>
          </div>
        </Field>
        <Field label="Data" required><Input type="date" value={data} onChange={(e) => setData(e.target.value)} /></Field>
        <Field label="Descrição (opcional)"><Input value={descricao} onChange={(e) => setDescricao(e.target.value)} maxLength={255} /></Field>
        <ErrorBox error={salvar.error} />
      </div>
    </Sheet>
  )
}
