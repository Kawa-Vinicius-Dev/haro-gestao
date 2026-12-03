import { useEffect, useMemo, useState } from 'react'
import { useNavigate, useParams } from 'react-router'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { AlertTriangle, Search } from 'lucide-react'
import { api } from '@/api/client'
import type { ContagemDetalhe, ItemEstoque, TipoContagem } from '@/api/types'
import { useToast } from '@/components/toast'
import { Button, Card, EmptyState, ErrorBox, Field, Input, PageHeader, Spinner, Textarea, cx } from '@/components/ui'
import { formatDataHora, formatNum } from '@/lib/format'

/**
 * Contagem diária (só itens diários) ou semanal (todos os itens). Os campos vêm
 * preenchidos com a quantidade atual; o gestor confere e ajusta o que mudou.
 */
export function ContagemPage() {
  const { tipo: tipoParam } = useParams()
  const tipo: TipoContagem = tipoParam === 'SEMANAL' ? 'SEMANAL' : 'DIARIA'
  const navigate = useNavigate()
  const qc = useQueryClient()
  const toast = useToast()
  const [busca, setBusca] = useState('')
  const [obs, setObs] = useState('')
  const [valores, setValores] = useState<Record<number, string>>({})

  const itens = useQuery({
    queryKey: ['estoque', 'itens', tipo],
    queryFn: () => api.get<ItemEstoque[]>('/estoque/itens', { diarios: tipo === 'DIARIA' }),
  })

  useEffect(() => {
    if (!itens.data) return
    setValores(Object.fromEntries(itens.data.map((i) => [i.id, i.quantidadeAtual == null ? '' : String(i.quantidadeAtual).replace('.', ',')])))
  }, [itens.data])

  const preenchidos = useMemo(() => Object.entries(valores).filter(([, v]) => v.trim() !== ''), [valores])

  const salvar = useMutation({
    mutationFn: () =>
      api.post<ContagemDetalhe>('/estoque/contagens', {
        tipo,
        observacao: obs || null,
        itens: preenchidos.map(([id, v]) => ({ itemId: Number(id), quantidade: Number(v.replace(',', '.')) })),
      }),
    onSuccess: (c) => {
      toast.ok('Contagem salva')
      qc.invalidateQueries({ queryKey: ['estoque'] })
      qc.invalidateQueries({ queryKey: ['resumo-gestor'] })
      navigate(`/gestor/estoque/contagens/${c.id}`)
    },
  })

  const lista = (itens.data ?? []).filter((i) => i.nome.toLowerCase().includes(busca.toLowerCase()))

  return (
    <div className="mx-auto max-w-2xl">
      <PageHeader title={tipo === 'DIARIA' ? 'Contagem diária' : 'Contagem semanal'}
        subtitle={tipo === 'DIARIA' ? 'Só os itens marcados como diários.' : 'Todos os itens da loja. Os valores já vêm com a última contagem.'} />
      {itens.isPending ? <Spinner /> : itens.error ? <ErrorBox error={itens.error} /> : itens.data.length === 0 ? (
        <EmptyState title="Nenhum item para contar">Cadastre itens {tipo === 'DIARIA' ? 'marcados como diários ' : ''}na tela de estoque.</EmptyState>
      ) : (
        <>
          <div className="relative mb-3">
            <Search className="pointer-events-none absolute left-3 top-3 size-5 text-stone-400" />
            <Input className="pl-10" placeholder="Buscar item" value={busca} onChange={(e) => setBusca(e.target.value)} />
          </div>
          <Card className="divide-y divide-stone-100 p-0 sm:p-0">
            {lista.map((i) => {
              const v = valores[i.id] ?? ''
              const num = v.trim() === '' ? null : Number(v.replace(',', '.'))
              const abaixo = num != null && num < i.estoqueMinimo
              return (
                <label key={i.id} className="flex items-center gap-3 px-4 py-3">
                  <div className="min-w-0 flex-1">
                    <p className="truncate font-medium">{i.nome}</p>
                    <p className={cx('flex items-center gap-1 text-xs', abaixo ? 'text-red-700' : 'text-stone-500')}>
                      {abaixo && <AlertTriangle className="size-3" />}
                      mínimo {formatNum(i.estoqueMinimo)} {i.unidade}
                      {i.quantidadeAtualizadaEm && ` · última ${formatDataHora(i.quantidadeAtualizadaEm)}`}
                    </p>
                  </div>
                  <div className="flex items-center gap-1.5">
                    <Input inputMode="decimal" aria-label={`Quantidade de ${i.nome}`} className={cx('w-24 text-right text-lg font-semibold tabular-nums', abaixo && 'ring-red-300')}
                      value={v} onChange={(e) => setValores((s) => ({ ...s, [i.id]: e.target.value }))} />
                    <span className="w-8 text-sm text-stone-500">{i.unidade}</span>
                  </div>
                </label>
              )
            })}
          </Card>
          <div className="mt-4"><Field label="Observação"><Textarea value={obs} onChange={(e) => setObs(e.target.value)} maxLength={500} placeholder="Ex.: chegou reposição de salmão" /></Field></div>
          <ErrorBox error={salvar.error} />
          <div className="pb-safe sticky bottom-16 mt-4 lg:bottom-4">
            <Button size="lg" className="w-full" loading={salvar.isPending} disabled={preenchidos.length === 0} onClick={() => salvar.mutate()}>
              Salvar contagem ({preenchidos.length} itens)
            </Button>
          </div>
        </>
      )}
    </div>
  )
}
