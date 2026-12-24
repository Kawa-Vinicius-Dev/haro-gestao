import { useState } from 'react'
import { AlertTriangle, ClipboardList, Lock, Printer, Unlock } from 'lucide-react'
import { useFechamentoSemana, useFolha } from '@/api/hooks'
import { useAuth } from '@/auth/AuthContext'
import { useConfirm } from '@/components/confirm'
import { SemanaFechadaAviso } from '@/components/SemanaFechada'
import { SemanaNav } from '@/components/SemanaNav'
import { ExportButtons } from '@/components/ExportButtons'
import { Avatar, Button, Card, EmptyState, ErrorBox, ListSkeleton, PageHeader, Stat, StatusBadge } from '@/components/ui'
import { formatBRL, formatData, formatDataCurta, formatDiaSemana, hojeISO, inicioSemanaPagamento, rotuloTurno } from '@/lib/format'

export function FolhaPage() {
  const [inicio, setInicio] = useState(() => inicioSemanaPagamento(hojeISO()))
  const q = useFolha(inicio)
  const { usuario } = useAuth()
  const ehDono = usuario?.papel === 'DONO'
  const fechamento = useFechamentoSemana()
  const confirmar = useConfirm()
  const pendentes = q.data?.motoboys.reduce((s, m) => s + m.diasPendentes, 0) ?? 0
  const terminou = q.data ? hojeISO() > q.data.fim : false

  async function fechar() {
    if (await confirmar({ titulo: 'Fechar a semana?', mensagem: 'Turnos e vales desta semana ficam só leitura. Só o dono pode reabrir depois.', confirmar: 'Fechar semana' })) {
      fechamento.mutate({ inicio, acao: 'fechar' })
    }
  }
  async function reabrir() {
    if (await confirmar({ titulo: 'Reabrir a semana?', mensagem: 'O gestor volta a poder lançar, editar e excluir turnos e vales desta semana.', confirmar: 'Reabrir', perigo: true })) {
      fechamento.mutate({ inicio, acao: 'reabrir' })
    }
  }

  return (
    <div>
      <PageHeader title="Folha semanal" subtitle={q.data && `Pagamento em ${formatData(q.data.dataPagamento)}`}
        actions={<>
          <ExportButtons path="/folhas/semanal/exportacao" query={{ data: inicio }} />
          <Button variant="ghost" className="hidden sm:inline-flex" icon={<Printer className="size-4" />} onClick={() => window.print()}>Imprimir</Button>
        </>} />
      <div className="no-print mb-4"><SemanaNav inicio={inicio} onChange={setInicio} /></div>

      {q.isPending ? <ListSkeleton /> : q.error ? <ErrorBox error={q.error} onRetry={() => q.refetch()} /> : (
        <>
          {q.data.fechamento ? (
            <SemanaFechadaAviso fechamento={q.data.fechamento}
              acao={ehDono && <Button size="sm" variant="secondary" className="no-print" icon={<Unlock className="size-4" />} loading={fechamento.isPending} onClick={reabrir}>Reabrir</Button>} />
          ) : (
            <div className="no-print mb-4 flex flex-wrap items-center gap-3 rounded-2xl bg-white px-4 py-3 text-sm ring-1 ring-stone-200/80">
              <div className="min-w-0 flex-1">
                <p className="font-semibold">Semana aberta</p>
                <p className="text-xs text-stone-500">
                  {!terminou ? `Dá para fechar depois de ${formatData(q.data.fim)}, quando a semana terminar.`
                    : pendentes > 0 ? `Aprove ou rejeite ${pendentes === 1 ? 'o dia pendente' : `os ${pendentes} dias pendentes`} (e vales pendentes) para fechar.`
                    : 'Conferiu tudo? Feche a semana para travar turnos e vales antes do pagamento.'}
                </p>
              </div>
              <Button size="sm" icon={<Lock className="size-4" />} disabled={!terminou || pendentes > 0} loading={fechamento.isPending} onClick={fechar}>Fechar semana</Button>
            </div>
          )}
          <div className="mb-5 grid grid-cols-2 gap-3 sm:grid-cols-3">
            <Stat label="Total a pagar" value={formatBRL(q.data.totalGeral)} tone="good" className="col-span-3 sm:col-span-1" />
            <Stat label="Entregas" value={q.data.totalEntregas} className="max-sm:col-span-1" />
            <Stat label="Vales" value={formatBRL(q.data.totalVales)} hint="não descontados" />
          </div>
          {q.data.motoboys.length === 0 ? <EmptyState icon={<ClipboardList className="size-6" />} title="Nenhum turno nesta semana" /> : (
            <div className="flex flex-col gap-4">
              {q.data.motoboys.map((m) => (
                <Card key={m.motoboyId} padded={false} className="break-inside-avoid overflow-hidden">
                  <div className="flex flex-wrap items-center gap-3 border-b border-stone-100 px-4 py-3">
                    <Avatar nome={m.nome} />
                    <div className="min-w-0 flex-1">
                      <h2 className="font-semibold">{m.nome}</h2>
                      {m.diasPendentes > 0 ? (
                        <p className="flex items-center gap-1 text-xs font-medium text-amber-700">
                          <AlertTriangle className="size-3.5" /> {m.diasPendentes} {m.diasPendentes === 1 ? 'dia aguardando' : 'dias aguardando'} aprovação
                        </p>
                      ) : <p className="text-xs text-stone-500">{m.dias.length} {m.dias.length === 1 ? 'dia' : 'dias'} · {m.totalEntregas} entregas</p>}
                    </div>
                    <div className="text-right">
                      <p className="text-lg font-bold text-emerald-700 tabular-nums">{formatBRL(m.total)}</p>
                      {m.totalVales > 0 && <p className="text-xs text-stone-500">vales {formatBRL(m.totalVales)}</p>}
                    </div>
                  </div>
                  {/* Celular: um cartão por dia. */}
                  <div className="divide-y divide-stone-100 sm:hidden print:hidden">
                    {m.dias.map((d) => (
                      <div key={d.jornadaId} className="flex items-center gap-3 px-4 py-2.5 text-sm">
                        <div className="w-11 text-center">
                          <p className="text-[11px] text-stone-500 uppercase">{formatDiaSemana(d.data)}</p>
                          <p className="font-semibold">{formatDataCurta(d.data)}</p>
                        </div>
                        <div className="min-w-0 flex-1">
                          <p className="truncate">{(Object.keys(d.turnos) as (keyof typeof d.turnos)[]).map((t) => rotuloTurno(t)).join(' + ') || '—'}</p>
                          <p className="text-xs text-stone-500">{d.entregas} entregas · {formatBRL(d.valorEntregas)}</p>
                        </div>
                        <div className="text-right">
                          <p className="font-semibold tabular-nums">{formatBRL(d.total)}</p>
                          {d.status !== 'APROVADO' && <StatusBadge status={d.status} />}
                        </div>
                      </div>
                    ))}
                  </div>
                  <div className="hidden overflow-x-auto sm:block print:block">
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
