import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { AlertTriangle, FileDown, Printer } from 'lucide-react'
import { api } from '@/api/client'
import type { FolhaSemanal } from '@/api/types'
import { SemanaNav } from '@/components/SemanaNav'
import { useToast } from '@/components/toast'
import { Button, Card, EmptyState, ErrorBox, PageHeader, Spinner, Stat, StatusBadge } from '@/components/ui'
import { formatBRL, formatData, formatDataCurta, formatDiaSemana, hojeISO, inicioSemanaPagamento } from '@/lib/format'

export function FolhaPage() {
  const toast = useToast()
  const [inicio, setInicio] = useState(() => inicioSemanaPagamento(hojeISO()))
  const q = useQuery({ queryKey: ['folha', inicio], queryFn: () => api.get<FolhaSemanal>('/folhas/semanal', { data: inicio }) })
  const exportar = (formato: 'PDF' | 'XLSX') =>
    api.download('/folhas/semanal/exportacao', { data: inicio, formato }).catch(toast.erro)

  return (
    <div>
      <PageHeader title="Folha semanal" subtitle={q.data && `Pagamento em ${formatData(q.data.dataPagamento)}`}
        actions={<>
          <Button variant="secondary" icon={<FileDown className="size-4" />} onClick={() => exportar('PDF')}>PDF</Button>
          <Button variant="secondary" icon={<FileDown className="size-4" />} onClick={() => exportar('XLSX')}>Excel</Button>
          <Button variant="ghost" className="hidden sm:inline-flex" icon={<Printer className="size-4" />} onClick={() => window.print()}>Imprimir</Button>
        </>} />
      <div className="no-print mb-4"><SemanaNav inicio={inicio} onChange={setInicio} /></div>

      {q.isPending ? <Spinner /> : q.error ? <ErrorBox error={q.error} /> : (
        <>
          <div className="mb-5 grid grid-cols-3 gap-3">
            <Stat label="Total a pagar" value={formatBRL(q.data.totalGeral)} tone="good" />
            <Stat label="Entregas" value={q.data.totalEntregas} />
            <Stat label="Vales" value={formatBRL(q.data.totalVales)} hint="não descontados" />
          </div>
          {q.data.motoboys.length === 0 ? <EmptyState title="Nenhum turno nesta semana" /> : (
            <div className="flex flex-col gap-4">
              {q.data.motoboys.map((m) => (
                <Card key={m.motoboyId} className="p-0 sm:p-0">
                  <div className="flex flex-wrap items-center justify-between gap-2 border-b border-stone-100 px-4 py-3">
                    <h2 className="font-semibold">{m.nome}</h2>
                    {m.diasPendentes > 0 && (
                      <span className="flex items-center gap-1 text-xs font-medium text-amber-700">
                        <AlertTriangle className="size-3.5" /> {m.diasPendentes} dia(s) aguardando aprovação
                      </span>
                    )}
                  </div>
                  <div className="overflow-x-auto">
                    <table className="w-full min-w-[620px] table-fixed text-sm">
                      <thead className="bg-stone-50 text-xs uppercase text-stone-500">
                        <tr>
                          <th className="w-28 px-4 py-2 text-left font-medium">Dia</th>
                          <th className="px-2 py-2 text-right font-medium">Manhã</th>
                          <th className="px-2 py-2 text-right font-medium">Intermédio</th>
                          <th className="px-2 py-2 text-right font-medium">Noite</th>
                          <th className="w-32 px-2 py-2 text-right font-medium">Entregas</th>
                          <th className="px-2 py-2 text-right font-medium">Total</th>
                          <th className="px-4 py-2 text-right font-medium">Status</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-stone-100 tabular-nums">
                        {m.dias.map((d) => (
                          <tr key={d.jornadaId}>
                            <td className="px-4 py-2"><span className="capitalize text-stone-500">{formatDiaSemana(d.data)}</span> {formatDataCurta(d.data)}</td>
                            <td className="px-2 py-2 text-right">{d.turnos.MANHA != null ? formatBRL(d.turnos.MANHA) : '—'}</td>
                            <td className="px-2 py-2 text-right">{d.turnos.TARDE != null ? formatBRL(d.turnos.TARDE) : '—'}</td>
                            <td className="px-2 py-2 text-right">{d.turnos.NOITE != null ? formatBRL(d.turnos.NOITE) : '—'}</td>
                            <td className="px-2 py-2 text-right">{d.entregas} <span className="text-xs text-stone-400">({formatBRL(d.valorEntregas)})</span></td>
                            <td className="px-2 py-2 text-right font-semibold">{formatBRL(d.total)}</td>
                            <td className="px-4 py-2 text-right"><StatusBadge status={d.status} /></td>
                          </tr>
                        ))}
                      </tbody>
                      <tfoot className="bg-stone-50 font-semibold tabular-nums">
                        <tr>
                          <td className="px-4 py-2" colSpan={4}>Total {m.nome.split(' ')[0]} {m.totalVales > 0 && <span className="font-normal text-stone-500">· vales {formatBRL(m.totalVales)}</span>}</td>
                          <td className="px-2 py-2 text-right">{m.totalEntregas}</td>
                          <td className="px-2 py-2 text-right text-emerald-700">{formatBRL(m.total)}</td>
                          <td />
                        </tr>
                      </tfoot>
                    </table>
                  </div>
                </Card>
              ))}
            </div>
          )}
        </>
      )}
    </div>
  )
}
