import { useEffect, useMemo, useRef, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { AlertTriangle, ArrowLeft, Check, Search } from 'lucide-react'
import { api } from '@/api/client'
import type { ContagemDetalhe, ItemEstoque, TipoContagem } from '@/api/types'
import { useToast } from '@/components/toast'
import { useConfirm } from '@/components/confirm'
import { DecimalInput } from '@/components/inputs'
import { Button, Card, EmptyState, ErrorBox, Field, Input, ListSkeleton, PageHeader, Segmented, Textarea, cx } from '@/components/ui'
import { formatDataHora, formatNum } from '@/lib/format'
import { formatarDecimal, parseDecimal } from '@/lib/mask'

type Filtro = 'todos' | 'pendentes' | 'abaixo'

const rascunhoKey = (tipo: TipoContagem) => `haro.contagem.${tipo}`

function lerRascunho(tipo: TipoContagem): Record<number, string> | null {
  try {
    const bruto = localStorage.getItem(rascunhoKey(tipo))
    return bruto ? JSON.parse(bruto) : null
  } catch {
    return null
  }
}

function salvarRascunho(tipo: TipoContagem, valores: Record<number, string> | null) {
  try {
    if (valores) localStorage.setItem(rascunhoKey(tipo), JSON.stringify(valores))
    else localStorage.removeItem(rascunhoKey(tipo))
  } catch {
    /* sem armazenamento: segue sem rascunho */
  }
}

/**
 * Contagem diária (só itens diários) ou semanal (todos os itens). Os campos vêm preenchidos com a
 * quantidade atual; o gestor confere e ajusta o que mudou. O progresso fica salvo no aparelho
 * até a contagem ser enviada, para não perder nada se o celular bloquear no meio.
 */
export function ContagemPage() {
  const { tipo: tipoParam } = useParams()
  const tipo: TipoContagem = tipoParam === 'SEMANAL' ? 'SEMANAL' : 'DIARIA'
  const navigate = useNavigate()
  const qc = useQueryClient()
  const toast = useToast()
  const confirmar = useConfirm()
  const [busca, setBusca] = useState('')
  const [filtro, setFiltro] = useState<Filtro>('todos')
  const [obs, setObs] = useState('')
  const [valores, setValores] = useState<Record<number, string>>({})
  const [conferidos, setConferidos] = useState<Set<number>>(new Set())
  const campos = useRef(new Map<number, HTMLInputElement>())

  const itens = useQuery({
    queryKey: ['estoque', 'itens', tipo],
    queryFn: () => api.get<ItemEstoque[]>('/estoque/itens', { diarios: tipo === 'DIARIA' }),
  })

  useEffect(() => {
    if (!itens.data) return
    const base = Object.fromEntries(itens.data.map((i) => [i.id, formatarDecimal(i.quantidadeAtual)]))
    const rascunho = lerRascunho(tipo)
    if (rascunho) {
      setValores({ ...base, ...rascunho })
      setConferidos(new Set(Object.keys(rascunho).map(Number)))
    } else {
      setValores(base)
    }
  }, [itens.data, tipo])

  const original = useMemo(
    () => Object.fromEntries((itens.data ?? []).map((i) => [i.id, i.quantidadeAtual])),
    [itens.data],
  )

  function alterar(id: number, v: string) {
    setValores((s) => ({ ...s, [id]: v }))
    setConferidos((c) => (c.has(id) ? c : new Set(c).add(id)))
  }

  // Guarda no aparelho só o que foi mexido.
  useEffect(() => {
    if (conferidos.size === 0) return
    salvarRascunho(tipo, Object.fromEntries([...conferidos].map((k) => [k, valores[k] ?? ''])))
  }, [conferidos, valores, tipo])

  const preenchidos = useMemo(() => Object.entries(valores).filter(([, v]) => v.trim() !== ''), [valores])
  const total = itens.data?.length ?? 0

  const salvar = useMutation({
    mutationFn: () =>
      api.post<ContagemDetalhe>('/estoque/contagens', {
        tipo,
        observacao: obs.trim() || null,
        itens: preenchidos.map(([id, v]) => ({ itemId: Number(id), quantidade: parseDecimal(v) ?? 0 })),
      }),
    onSuccess: (c) => {
      salvarRascunho(tipo, null)
      toast.ok('Contagem salva')
      qc.invalidateQueries({ queryKey: ['estoque'] })
      qc.invalidateQueries({ queryKey: ['resumo-gestor'] })
      navigate(`/gestor/estoque/contagens/${c.id}`)
    },
  })

  async function enviar() {
    const faltando = total - preenchidos.length
    if (faltando > 0 && !(await confirmar({
      titulo: `${faltando} ${faltando === 1 ? 'item ficou' : 'itens ficaram'} sem quantidade`,
      mensagem: 'Itens sem quantidade não entram nesta contagem e mantêm o valor atual. Salvar assim mesmo?',
      confirmar: 'Salvar contagem',
    }))) return
    salvar.mutate()
  }

  async function descartar() {
    if (await confirmar({ titulo: 'Descartar o que foi digitado?', confirmar: 'Descartar', perigo: true })) {
      salvarRascunho(tipo, null)
      setConferidos(new Set())
      itens.refetch()
      setValores(Object.fromEntries((itens.data ?? []).map((i) => [i.id, formatarDecimal(i.quantidadeAtual)])))
    }
  }

  const lista = (itens.data ?? []).filter((i) => {
    if (!i.nome.toLowerCase().includes(busca.toLowerCase())) return false
    const n = parseDecimal(valores[i.id] ?? '')
    if (filtro === 'pendentes') return !conferidos.has(i.id)
    if (filtro === 'abaixo') return n != null && n < i.estoqueMinimo
    return true
  })

  /** Enter/"próximo" no teclado do celular pula para o item seguinte. */
  function proximo(id: number) {
    const idx = lista.findIndex((i) => i.id === id)
    const seguinte = lista[idx + 1]
    if (seguinte) campos.current.get(seguinte.id)?.focus()
    else (document.activeElement as HTMLElement | null)?.blur()
  }

  return (
    <div className="mx-auto max-w-2xl">
      <PageHeader title={tipo === 'DIARIA' ? 'Contagem diária' : 'Contagem semanal'}
        back={<Link to="/gestor/estoque" className="mb-1 inline-flex items-center gap-1 text-sm text-stone-500 hover:text-stone-800"><ArrowLeft className="size-4" /> Estoque</Link>}
        subtitle={tipo === 'DIARIA' ? 'Só os itens marcados como diários. Confira e ajuste o que mudou.' : 'Todos os itens da loja. Os campos já vêm com a última quantidade.'} />
      {itens.isPending ? <ListSkeleton rows={6} /> : itens.error ? <ErrorBox error={itens.error} onRetry={() => itens.refetch()} /> : itens.data.length === 0 ? (
        <EmptyState title="Nenhum item para contar" action={<Link to="/gestor/estoque"><Button variant="secondary">Cadastrar itens</Button></Link>}>
          Cadastre itens {tipo === 'DIARIA' ? 'marcados como diários ' : ''}na tela de estoque.
        </EmptyState>
      ) : (
        <>
          <Card className="mb-3 flex flex-col gap-3">
            <div className="flex items-center justify-between text-sm">
              <span className="font-medium text-stone-700">{conferidos.size} de {total} conferidos</span>
              {conferidos.size > 0 && <button onClick={descartar} className="text-xs font-semibold text-stone-500 hover:text-red-600">Descartar</button>}
            </div>
            <div className="h-2 overflow-hidden rounded-full bg-stone-100" role="progressbar" aria-valuemin={0} aria-valuemax={total} aria-valuenow={conferidos.size}>
              <div className="h-full rounded-full bg-emerald-500 transition-all" style={{ width: `${total ? (conferidos.size / total) * 100 : 0}%` }} />
            </div>
            <div className="flex flex-wrap items-center gap-2">
              <div className="relative min-w-40 flex-1">
                <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-stone-400" />
                <Input className="pl-9" type="search" placeholder="Buscar item" value={busca} onChange={(e) => setBusca(e.target.value)} />
              </div>
              <Segmented<Filtro> size="sm" value={filtro} onChange={setFiltro}
                options={[{ value: 'todos', label: 'Todos' }, { value: 'pendentes', label: 'A conferir' }, { value: 'abaixo', label: 'Abaixo do mín.' }]} />
            </div>
          </Card>

          {lista.length === 0 ? (
            <EmptyState title={filtro === 'pendentes' ? 'Tudo conferido' : 'Nenhum item encontrado'} icon={filtro === 'pendentes' ? <Check className="size-6" /> : undefined} />
          ) : (
            <Card padded={false} className="divide-y divide-stone-100">
              {lista.map((i) => {
                const v = valores[i.id] ?? ''
                const num = parseDecimal(v)
                const abaixo = num != null && num < i.estoqueMinimo
                const antes = original[i.id]
                const mudou = num != null && antes != null && num !== antes
                const ok = conferidos.has(i.id)
                return (
                  <div key={i.id} className={cx('flex items-center gap-3 px-4 py-3 transition', ok && 'bg-emerald-50/40')}>
                    <span className={cx('flex size-6 shrink-0 items-center justify-center rounded-full', ok ? 'bg-emerald-500 text-white' : 'ring-1 ring-stone-300')}>
                      {ok && <Check className="size-3.5" />}
                    </span>
                    <div className="min-w-0 flex-1">
                      <p className="truncate font-medium">{i.nome}</p>
                      <p className={cx('flex flex-wrap items-center gap-x-1 text-xs', abaixo ? 'font-medium text-red-700' : 'text-stone-500')}>
                        {abaixo && <AlertTriangle className="size-3" />}
                        mín. {formatNum(i.estoqueMinimo)} {i.unidade}
                        {mudou && <span className="text-stone-500">· antes {formatNum(antes)}</span>}
                        {!mudou && i.quantidadeAtualizadaEm && <span className="hidden sm:inline">· {formatDataHora(i.quantidadeAtualizadaEm)}</span>}
                      </p>
                    </div>
                    <DecimalInput
                      ref={(el) => { if (el) campos.current.set(i.id, el); else campos.current.delete(i.id) }}
                      aria-label={`Quantidade de ${i.nome}`}
                      unidade={i.unidade}
                      enterKeyHint="next"
                      className="w-32 shrink-0"
                      inputClassName={cx('h-12 text-lg font-semibold', abaixo && 'ring-red-300')}
                      value={v}
                      onFocus={(e) => e.currentTarget.select()}
                      onBlur={() => setConferidos((c) => (c.has(i.id) ? c : new Set(c).add(i.id)))}
                      onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); proximo(i.id) } }}
                      onChange={(nv) => alterar(i.id, nv)}
                    />
                  </div>
                )
              })}
            </Card>
          )}
          <div className="mt-4"><Field label="Observação"><Textarea value={obs} onChange={(e) => setObs(e.target.value)} maxLength={500} placeholder="Ex.: chegou reposição de salmão" /></Field></div>
          <div className="mt-3"><ErrorBox error={salvar.error} /></div>
          <div className="sticky bottom-[4.75rem] z-10 mt-4 lg:bottom-4">
            <Button size="lg" className="w-full shadow-lg" loading={salvar.isPending} disabled={preenchidos.length === 0} onClick={enviar}>
              Salvar contagem · {preenchidos.length} {preenchidos.length === 1 ? 'item' : 'itens'}
            </Button>
          </div>
        </>
      )}
    </div>
  )
}
