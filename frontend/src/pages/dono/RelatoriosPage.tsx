import { useState, type ReactNode } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { Boxes, ClipboardList, FileDown, Landmark, ShoppingCart } from 'lucide-react'
import { api } from '@/api/client'
import type { ContagemDetalhe } from '@/api/types'
import { PeriodoPicker, periodoDe } from '@/components/PeriodoPicker'
import { SemanaNav } from '@/components/SemanaNav'
import { useToast } from '@/components/toast'
import { Button, Card, PageHeader } from '@/components/ui'
import { formatDataHora, hojeISO, inicioSemanaPagamento } from '@/lib/format'

export function RelatoriosPage() {
  const toast = useToast()
  const [semana, setSemana] = useState(() => inicioSemanaPagamento(hojeISO()))
  const [periodo, setPeriodo] = useState(() => periodoDe('mes'))
  const baixar = (path: string, query: Record<string, string>) => api.download(path, query).catch(toast.erro)
  const ultimaDiaria = useQuery({ queryKey: ['estoque', 'ultima', 'DIARIA'], queryFn: () => api.get<ContagemDetalhe>('/estoque/contagens/ultima', { tipo: 'DIARIA' }), retry: false })
  const ultimaSemanal = useQuery({ queryKey: ['estoque', 'ultima', 'SEMANAL'], queryFn: () => api.get<ContagemDetalhe>('/estoque/contagens/ultima', { tipo: 'SEMANAL' }), retry: false })

  return (
    <div className="mx-auto max-w-3xl">
      <PageHeader title="Relatórios" subtitle="Baixe em PDF para imprimir ou Excel para trabalhar os números." />
      <div className="flex flex-col gap-4">
        <Relatorio icon={<ClipboardList />} titulo="Folha semanal dos motoboys" descricao="Por motoboy e por dia: turnos, entregas, totais e vales."
          filtro={<SemanaNav inicio={semana} onChange={setSemana} />}
          onBaixar={(f) => baixar('/folhas/semanal/exportacao', { data: semana, formato: f })} />
        <Relatorio icon={<Landmark />} titulo="Financeiro" descricao="Receitas e despesas por categoria, com o custo de motoboys e o resultado."
          filtro={<PeriodoPicker value={periodo} onChange={setPeriodo} />}
          onBaixar={(f) => baixar('/financeiro/exportacao', { inicio: periodo.inicio, fim: periodo.fim, formato: f })} />
        {[{ q: ultimaDiaria, rotulo: 'Última contagem diária' }, { q: ultimaSemanal, rotulo: 'Última contagem semanal' }].map(({ q, rotulo }) => (
          <Relatorio key={rotulo} icon={<Boxes />} titulo={rotulo}
            descricao={q.data ? `Feita em ${formatDataHora(q.data.realizadaEm)} por ${q.data.responsavel}. Item por item, com variação e valor.` : 'Nenhuma contagem registrada ainda.'}
            filtro={q.data && <Link className="text-sm font-medium text-brand-700" to={`/gestor/estoque/contagens/${q.data.id}`}>Ver na tela →</Link>}
            onBaixar={q.data ? (f) => baixar(`/estoque/contagens/${q.data.id}/exportacao`, { formato: f }) : undefined} />
        ))}
        <Relatorio icon={<ShoppingCart />} titulo="Lista de compras" descricao="Itens abaixo do mínimo com quantidade sugerida e custo estimado."
          onBaixar={(f) => baixar('/estoque/lista-compras/exportacao', { formato: f })} />
      </div>
    </div>
  )
}

function Relatorio({ icon, titulo, descricao, filtro, onBaixar }: {
  icon: ReactNode; titulo: string; descricao: string; filtro?: ReactNode; onBaixar?: (f: 'PDF' | 'XLSX') => void
}) {
  return (
    <Card className="flex flex-col gap-3">
      <div className="flex items-start gap-3">
        <div className="rounded-xl bg-brand-50 p-2.5 text-brand-700 [&_svg]:size-5">{icon}</div>
        <div className="min-w-0 flex-1">
          <h2 className="font-semibold">{titulo}</h2>
          <p className="text-sm text-stone-500">{descricao}</p>
        </div>
      </div>
      {filtro}
      {onBaixar && (
        <div className="flex gap-2">
          <Button variant="secondary" icon={<FileDown className="size-4" />} onClick={() => onBaixar('PDF')}>PDF</Button>
          <Button variant="secondary" icon={<FileDown className="size-4" />} onClick={() => onBaixar('XLSX')}>Excel</Button>
        </div>
      )}
    </Card>
  )
}
