import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Pencil, Plus, Trash2 } from 'lucide-react'
import { api } from '@/api/client'
import type { Lancamento, Page, TipoLancamento } from '@/api/types'
import { PeriodoPicker, periodoDe } from '@/components/PeriodoPicker'
import { useToast } from '@/components/toast'
import { Button, Card, EmptyState, ErrorBox, Field, Input, PageHeader, Segmented, Sheet, Spinner, cx } from '@/components/ui'
import { formatBRL, formatDataCurta, hojeISO } from '@/lib/format'

const CATEGORIAS: Record<TipoLancamento, string[]> = {
  RECEITA: ['Vendas salão', 'Vendas delivery', 'iFood', 'Outros'],
  DESPESA: ['Fornecedores', 'Peixes', 'Embalagens', 'Aluguel', 'Energia', 'Água', 'Gás', 'Salários', 'Impostos', 'Manutenção', 'Marketing', 'Outros'],
}

export function LancamentosPage() {
  const qc = useQueryClient()
  const toast = useToast()
  const [periodo, setPeriodo] = useState(() => periodoDe('mes'))
  const [pagina, setPagina] = useState(0)
  const [form, setForm] = useState<{ aberto: boolean; l?: Lancamento }>({ aberto: false })
  const q = useQuery({
    queryKey: ['lancamentos', periodo.inicio, periodo.fim, pagina],
    queryFn: () => api.get<Page<Lancamento>>('/financeiro/lancamentos', { inicio: periodo.inicio, fim: periodo.fim, page: pagina, size: 50 }),
  })
  const excluir = useMutation({
    mutationFn: (id: number) => api.delete(`/financeiro/lancamentos/${id}`),
    onSuccess: () => { toast.ok('Lançamento excluído'); qc.invalidateQueries({ queryKey: ['lancamentos'] }); qc.invalidateQueries({ queryKey: ['dashboard'] }) },
    onError: toast.erro,
  })

  return (
    <div className="mx-auto max-w-3xl">
      <PageHeader title="Receitas e despesas" subtitle="O custo com motoboys entra sozinho no dashboard; não precisa lançar."
        actions={<Button icon={<Plus className="size-4" />} onClick={() => setForm({ aberto: true })}>Novo lançamento</Button>} />
      <div className="mb-4"><PeriodoPicker value={periodo} onChange={(p) => { setPeriodo(p); setPagina(0) }} /></div>
      {q.isPending ? <Spinner /> : q.error ? <ErrorBox error={q.error} /> : q.data.content.length === 0 ? <EmptyState title="Nenhum lançamento no período" /> : (
        <>
          <Card className="divide-y divide-stone-100 p-0 sm:p-0">
            {q.data.content.map((l) => (
              <div key={l.id} className="flex items-center gap-3 px-4 py-3">
                <span className="w-12 shrink-0 text-sm text-stone-500 tabular-nums">{formatDataCurta(l.data)}</span>
                <div className="min-w-0 flex-1">
                  <p className="truncate font-medium">{l.categoria}</p>
                  {l.descricao && <p className="truncate text-xs text-stone-500">{l.descricao}</p>}
                </div>
                <span className={cx('font-semibold tabular-nums', l.tipo === 'RECEITA' ? 'text-emerald-700' : 'text-red-700')}>
                  {l.tipo === 'RECEITA' ? '+' : '−'} {formatBRL(l.valor)}
                </span>
                <div className="flex shrink-0">
                  <button className="rounded-lg p-2 text-stone-500 hover:bg-stone-100" aria-label="Editar" onClick={() => setForm({ aberto: true, l })}><Pencil className="size-4" /></button>
                  <button className="rounded-lg p-2 text-red-600 hover:bg-red-50" aria-label="Excluir" onClick={() => window.confirm('Excluir este lançamento?') && excluir.mutate(l.id)}><Trash2 className="size-4" /></button>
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
      {form.aberto && <LancamentoForm key={form.l?.id ?? 'novo'} lancamento={form.l} onClose={() => setForm({ aberto: false })} />}
    </div>
  )
}

function LancamentoForm({ lancamento, onClose }: { lancamento?: Lancamento; onClose: () => void }) {
  const qc = useQueryClient()
  const toast = useToast()
  const [tipo, setTipo] = useState<TipoLancamento>(lancamento?.tipo ?? 'DESPESA')
  const [categoria, setCategoria] = useState(lancamento?.categoria ?? '')
  const [descricao, setDescricao] = useState(lancamento?.descricao ?? '')
  const [valor, setValor] = useState(lancamento ? String(lancamento.valor).replace('.', ',') : '')
  const [data, setData] = useState(lancamento?.data ?? hojeISO())
  const salvar = useMutation({
    mutationFn: () => {
      const body = { tipo, categoria, descricao: descricao || null, valor: Number(valor.replace(',', '.')), data }
      return lancamento ? api.put(`/financeiro/lancamentos/${lancamento.id}`, body) : api.post('/financeiro/lancamentos', body)
    },
    onSuccess: () => {
      toast.ok('Lançamento salvo')
      qc.invalidateQueries({ queryKey: ['lancamentos'] })
      qc.invalidateQueries({ queryKey: ['dashboard'] })
      onClose()
    },
  })
  return (
    <Sheet open onClose={onClose} title={lancamento ? 'Editar lançamento' : 'Novo lançamento'}
      footer={<Button className="flex-1" size="lg" loading={salvar.isPending} disabled={!categoria || !valor} onClick={() => salvar.mutate()}>Salvar</Button>}>
      <div className="flex flex-col gap-4">
        <Segmented value={tipo} onChange={setTipo} options={[{ value: 'DESPESA', label: 'Despesa' }, { value: 'RECEITA', label: 'Receita' }]} />
        <Field label="Categoria">
          <Input list="categorias" value={categoria} onChange={(e) => setCategoria(e.target.value)} placeholder="Escolha ou digite" />
          <datalist id="categorias">{CATEGORIAS[tipo].map((c) => <option key={c} value={c} />)}</datalist>
        </Field>
        <div className="grid grid-cols-2 gap-3">
          <Field label="Valor (R$)"><Input inputMode="decimal" value={valor} onChange={(e) => setValor(e.target.value)} /></Field>
          <Field label="Data"><Input type="date" value={data} onChange={(e) => setData(e.target.value)} /></Field>
        </div>
        <Field label="Descrição (opcional)"><Input value={descricao} onChange={(e) => setDescricao(e.target.value)} maxLength={255} /></Field>
        <ErrorBox error={salvar.error} />
      </div>
    </Sheet>
  )
}
