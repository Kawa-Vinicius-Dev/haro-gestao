import { useState, type ReactNode } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { Boxes, ClipboardList, Landmark, ShoppingCart } from 'lucide-react'
import { api } from '@/api/client'
import type { ContagemDetalhe } from '@/api/types'
import { PeriodoPicker, periodoDe } from '@/components/PeriodoPicker'
import { SemanaNav } from '@/components/SemanaNav'
import { ExportButtons } from '@/components/ExportButtons'
import { Card, PageHeader } from '@/components/ui'
import { formatDataHora, hojeISO, inicioSemanaPagamento } from '@/lib/format'

export function RelatoriosPage() {
  const [semana, setSemana] = useState(() => inicioSemanaPagamento(hojeISO()))
  const [periodo, setPeriodo] = useState(() => periodoDe('mes'))
  const ultimaDiaria = useQuery({ queryKey: ['estoque', 'ultima', 'DIARIA'], queryFn: () => api.get<ContagemDetalhe>('/estoque/contagens/ultima', { tipo: 'DIARIA' }), retry: false })
  const ultimaSemanal = useQuery({ queryKey: ['estoque', 'ultima', 'SEMANAL'], queryFn: () => api.get<ContagemDetalhe>('/estoque/contagens/ultima', { tipo: 'SEMANAL' }), retry: false })

  return (
    <div className="mx-auto max-w-3xl">
      <PageHeader title="Relatórios" subtitle="Baixe em PDF para imprimir ou Excel para trabalhar os números." />
      <div className="flex flex-col gap-4">
        <Relatorio icon={<ClipboardList />} titulo="Folha semanal dos motoboys" descricao="Por motoboy e por dia: turnos, entregas, totais e vales."
          filtro={<SemanaNav inicio={semana} onChange={setSemana} />}
          exportar={{ path: '/folhas/semanal/exportacao', query: { data: semana } }} />
        <Relatorio icon={<Landmark />} titulo="Financeiro" descricao="Receitas e despesas por categoria, com o custo de motoboys e o resultado."
          filtro={<PeriodoPicker value={periodo} onChange={setPeriodo} />}
          exportar={{ path: '/financeiro/exportacao', query: { inicio: periodo.inicio, fim: periodo.fim } }} />
        {[{ q: ultimaDiaria, rotulo: 'Última contagem diária' }, { q: ultimaSemanal, rotulo: 'Última contagem semanal' }].map(({ q, rotulo }) => (
          <Relatorio key={rotulo} icon={<Boxes />} titulo={rotulo}
            descricao={q.data ? `Feita em ${formatDataHora(q.data.realizadaEm)} por ${q.data.responsavel}. Item por item, com variação e valor.` : 'Nenhuma contagem registrada ainda.'}
            filtro={q.data && <Link className="text-sm font-medium text-brand-700" to={`/gestor/estoque/contagens/${q.data.id}`}>Ver na tela →</Link>}
            exportar={q.data ? { path: `/estoque/contagens/${q.data.id}/exportacao` } : undefined} />
        ))}
        <Relatorio icon={<ShoppingCart />} titulo="Lista de compras" descricao="Itens abaixo do mínimo com quantidade sugerida e custo estimado."
          exportar={{ path: '/estoque/lista-compras/exportacao' }} />
      </div>
    </div>
  )
}

function Relatorio({ icon, titulo, descricao, filtro, exportar }: {
  icon: ReactNode; titulo: string; descricao: string; filtro?: ReactNode; exportar?: { path: string; query?: Record<string, string> }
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
      {exportar && (
        <div className="flex gap-2">
          <ExportButtons path={exportar.path} query={exportar.query} />
        </div>
      )}
    </Card>
  )
}
