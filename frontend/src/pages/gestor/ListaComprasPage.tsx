import { useQuery } from '@tanstack/react-query'
import { FileDown, PartyPopper } from 'lucide-react'
import { api } from '@/api/client'
import type { ListaCompras } from '@/api/types'
import { useToast } from '@/components/toast'
import { Button, Card, EmptyState, ErrorBox, PageHeader, Spinner } from '@/components/ui'
import { formatBRL, formatNum } from '@/lib/format'

export function ListaComprasPage() {
  const toast = useToast()
  const q = useQuery({ queryKey: ['estoque', 'compras'], queryFn: () => api.get<ListaCompras>('/estoque/lista-compras') })
  const exportar = (formato: 'PDF' | 'XLSX') => api.download('/estoque/lista-compras/exportacao', { formato }).catch(toast.erro)
  return (
    <div className="mx-auto max-w-2xl">
      <PageHeader title="Lista de compras" subtitle="Itens abaixo do mínimo pela última contagem."
        actions={<>
          <Button variant="secondary" icon={<FileDown className="size-4" />} onClick={() => exportar('PDF')}>PDF</Button>
          <Button variant="secondary" icon={<FileDown className="size-4" />} onClick={() => exportar('XLSX')}>Excel</Button>
        </>} />
      {q.isPending ? <Spinner /> : q.error ? <ErrorBox error={q.error} /> : q.data.itens.length === 0 ? (
        <EmptyState icon={<PartyPopper className="size-8" />} title="Nada para comprar">Todos os itens contados estão acima do mínimo.</EmptyState>
      ) : (
        <>
          <Card className="divide-y divide-stone-100 p-0 sm:p-0">
            {q.data.itens.map((i) => (
              <div key={i.itemId} className="flex items-center gap-3 px-4 py-3">
                <div className="min-w-0 flex-1">
                  <p className="font-medium">{i.nome}</p>
                  <p className="text-xs text-stone-500">tem {formatNum(i.quantidadeAtual)} · mínimo {formatNum(i.estoqueMinimo)} {i.unidade}</p>
                </div>
                <div className="text-right">
                  <p className="font-semibold text-brand-700">+{formatNum(i.quantidadeSugerida)} {i.unidade}</p>
                  {i.custoEstimado != null && <p className="text-xs text-stone-500">{formatBRL(i.custoEstimado)}</p>}
                </div>
              </div>
            ))}
          </Card>
          <p className="mt-3 text-right text-sm text-stone-600">Custo estimado: <b>{formatBRL(q.data.custoEstimado)}</b></p>
        </>
      )}
    </div>
  )
}
