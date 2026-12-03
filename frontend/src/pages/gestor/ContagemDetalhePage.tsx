import { useParams } from 'react-router'
import { useQuery } from '@tanstack/react-query'
import { AlertTriangle, ArrowDown, ArrowUp, FileDown } from 'lucide-react'
import { api } from '@/api/client'
import type { ContagemDetalhe } from '@/api/types'
import { useToast } from '@/components/toast'
import { Button, Card, ErrorBox, PageHeader, Spinner, Stat, cx } from '@/components/ui'
import { formatBRL, formatDataHora, formatNum } from '@/lib/format'

export function ContagemDetalhePage() {
  const { id } = useParams()
  const toast = useToast()
  const q = useQuery({ queryKey: ['estoque', 'contagem', id], queryFn: () => api.get<ContagemDetalhe>(`/estoque/contagens/${id}`) })
  const exportar = (formato: 'PDF' | 'XLSX') => api.download(`/estoque/contagens/${id}/exportacao`, { formato }).catch(toast.erro)

  if (q.isPending) return <Spinner />
  if (q.error) return <ErrorBox error={q.error} />
  const c = q.data
  return (
    <div>
      <PageHeader title={`Contagem ${c.tipo === 'DIARIA' ? 'diária' : 'semanal'}`}
        subtitle={<>Feita em {formatDataHora(c.realizadaEm)} por <b>{c.responsavel}</b>{c.contagemAnteriorEm && ` · comparada com ${formatDataHora(c.contagemAnteriorEm)}`}</>}
        actions={<>
          <Button variant="secondary" icon={<FileDown className="size-4" />} onClick={() => exportar('PDF')}>PDF</Button>
          <Button variant="secondary" icon={<FileDown className="size-4" />} onClick={() => exportar('XLSX')}>Excel</Button>
        </>} />
      <div className="mb-4 grid grid-cols-3 gap-3">
        <Stat label="Itens" value={c.itens.length} />
        <Stat label="Abaixo do mínimo" value={c.itensAbaixoDoMinimo} tone={c.itensAbaixoDoMinimo ? 'bad' : 'good'} />
        <Stat label="Valor em estoque" value={formatBRL(c.valorTotal)} />
      </div>
      {c.observacao && <p className="mb-4 rounded-xl bg-amber-50 px-4 py-3 text-sm text-amber-900">{c.observacao}</p>}
      <Card className="overflow-x-auto p-0 sm:p-0">
        <table className="w-full min-w-[520px] text-sm">
          <thead className="bg-stone-50 text-xs uppercase text-stone-500">
            <tr>
              <th className="px-4 py-2 text-left font-medium">Item</th>
              <th className="px-2 py-2 text-right font-medium">Quantidade</th>
              <th className="px-2 py-2 text-right font-medium">Anterior</th>
              <th className="px-2 py-2 text-right font-medium">Variação</th>
              <th className="px-2 py-2 text-right font-medium">Mínimo</th>
              <th className="px-4 py-2 text-right font-medium">Valor</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-stone-100 tabular-nums">
            {c.itens.map((l) => (
              <tr key={l.itemId} className={l.abaixoDoMinimo ? 'bg-red-50/50' : ''}>
                <td className="px-4 py-2 font-medium">{l.abaixoDoMinimo && <AlertTriangle className="mr-1 inline size-3.5 text-red-600" />}{l.nome}</td>
                <td className="px-2 py-2 text-right font-semibold">{formatNum(l.quantidade)} {l.unidade}</td>
                <td className="px-2 py-2 text-right text-stone-500">{formatNum(l.quantidadeAnterior)}</td>
                <td className={cx('px-2 py-2 text-right', l.variacao != null && l.variacao > 0 && 'text-emerald-700', l.variacao != null && l.variacao < 0 && 'text-red-700')}>
                  {l.variacao == null ? '—' : <>{l.variacao > 0 ? <ArrowUp className="inline size-3" /> : l.variacao < 0 ? <ArrowDown className="inline size-3" /> : null}{formatNum(Math.abs(l.variacao))}</>}
                </td>
                <td className="px-2 py-2 text-right text-stone-500">{formatNum(l.estoqueMinimo)}</td>
                <td className="px-4 py-2 text-right">{formatBRL(l.valor)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </Card>
      <p className="mt-2 text-xs text-stone-500">Variação positiva indica reposição; negativa indica consumo desde a contagem anterior do mesmo tipo.</p>
    </div>
  )
}
