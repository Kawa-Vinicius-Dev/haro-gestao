import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Check, PartyPopper, Share2 } from 'lucide-react'
import { api } from '@/api/client'
import type { ListaCompras } from '@/api/types'
import { ExportButtons } from '@/components/ExportButtons'
import { useToast } from '@/components/toast'
import { Button, Card, EmptyState, ErrorBox, ListSkeleton, PageHeader, cx } from '@/components/ui'
import { formatBRL, formatData, formatNum, hojeISO } from '@/lib/format'

/** Itens abaixo do mínimo. Dá para ticar o que já está no carrinho e mandar a lista pelo WhatsApp. */
export function ListaComprasPage() {
  const toast = useToast()
  const q = useQuery({ queryKey: ['estoque', 'compras'], queryFn: () => api.get<ListaCompras>('/estoque/lista-compras') })
  const [marcados, setMarcados] = useState<Set<number>>(new Set())
  const alternar = (id: number) => setMarcados((s) => { const n = new Set(s); if (n.has(id)) n.delete(id); else n.add(id); return n })

  async function compartilhar() {
    if (!q.data) return
    const texto = [`*Lista de compras – ${formatData(hojeISO())}*`, '',
      ...q.data.itens.map((i) => `• ${i.nome}: ${formatNum(i.quantidadeSugerida)} ${i.unidade}`),
      '', `Custo estimado: ${formatBRL(q.data.custoEstimado)}`].join('\n')
    try {
      if (navigator.share) await navigator.share({ text: texto })
      else {
        await navigator.clipboard.writeText(texto)
        toast.ok('Lista copiada. É só colar no WhatsApp.')
      }
    } catch {
      /* compartilhamento cancelado */
    }
  }

  return (
    <div className="mx-auto max-w-2xl">
      <PageHeader title="Lista de compras" subtitle="Itens abaixo do mínimo pela contagem mais recente."
        actions={q.data && q.data.itens.length > 0 && <>
          <Button variant="secondary" icon={<Share2 className="size-4" />} onClick={compartilhar}>Enviar</Button>
          <ExportButtons path="/estoque/lista-compras/exportacao" />
        </>} />
      {q.isPending ? <ListSkeleton /> : q.error ? <ErrorBox error={q.error} onRetry={() => q.refetch()} /> : q.data.itens.length === 0 ? (
        <EmptyState icon={<PartyPopper className="size-6" />} title="Nada para comprar">Todos os itens contados estão acima do mínimo.</EmptyState>
      ) : (
        <>
          <p className="mb-2 text-sm text-stone-500">{marcados.size} de {q.data.itens.length} no carrinho</p>
          <Card padded={false} className="divide-y divide-stone-100">
            {q.data.itens.map((i) => {
              const ok = marcados.has(i.itemId)
              return (
                <button key={i.itemId} type="button" onClick={() => alternar(i.itemId)} aria-pressed={ok}
                  className="flex w-full items-center gap-3 px-4 py-3 text-left transition hover:bg-stone-50">
                  <span className={cx('flex size-6 shrink-0 items-center justify-center rounded-md ring-1 transition', ok ? 'bg-emerald-500 text-white ring-emerald-500' : 'ring-stone-300')}>
                    {ok && <Check className="size-4" />}
                  </span>
                  <div className={cx('min-w-0 flex-1', ok && 'opacity-50')}>
                    <p className={cx('font-medium', ok && 'line-through')}>{i.nome}</p>
                    <p className="text-xs text-stone-500">tem {formatNum(i.quantidadeAtual)} · mínimo {formatNum(i.estoqueMinimo)} {i.unidade}</p>
                  </div>
                  <div className={cx('text-right', ok && 'opacity-50')}>
                    <p className="font-semibold text-brand-700 tabular-nums">+{formatNum(i.quantidadeSugerida)} {i.unidade}</p>
                    {i.custoEstimado != null && <p className="text-xs text-stone-500 tabular-nums">{formatBRL(i.custoEstimado)}</p>}
                  </div>
                </button>
              )
            })}
          </Card>
          <p className="mt-3 text-right text-sm text-stone-600">Custo estimado: <b className="tabular-nums">{formatBRL(q.data.custoEstimado)}</b></p>
        </>
      )}
    </div>
  )
}
