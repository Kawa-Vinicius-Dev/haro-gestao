import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from './client'
import type { ConfiguracaoPagamento, FolhaSemanal, Jornada, Status, Usuario, Vale } from './types'
import { useAuth } from '@/auth/AuthContext'
import { useToast } from '@/components/toast'

export const useMotoboys = () =>
  useQuery({ queryKey: ['motoboys'], queryFn: () => api.get<Usuario[]>('/usuarios/motoboys') })

export const useConfigPagamento = () =>
  useQuery({ queryKey: ['config-pagamento'], queryFn: () => api.get<ConfiguracaoPagamento>('/configuracao-pagamento') })

/** Folha da semana que começa em `inicio`; também diz se a semana está fechada. */
export const useFolha = (inicio: string) =>
  useQuery({ queryKey: ['folha', inicio], queryFn: () => api.get<FolhaSemanal>('/folhas/semanal', { data: inicio }) })

/** Semana fechada fica só leitura para turnos e vales. */
export const useSemanaFechada = (inicio: string) => useFolha(inicio).data?.fechamento ?? null

/** Só o gestor lança, aprova, edita e exclui vales; o dono apenas consulta. */
export const usePodeAlterarVales = () => useAuth().usuario?.papel === 'GESTOR'

/** Fecha (gestor) ou reabre (dono) a semana de pagamento. */
export function useFechamentoSemana() {
  const qc = useQueryClient()
  const toast = useToast()
  return useMutation({
    mutationFn: ({ inicio, acao }: { inicio: string; acao: 'fechar' | 'reabrir' }) =>
      acao === 'fechar'
        ? api.post<void>(`/folhas/semanal/fechamento?data=${inicio}`)
        : api.delete(`/folhas/semanal/fechamento?data=${inicio}`),
    onSuccess: (_, v) => {
      toast.ok(v.acao === 'fechar' ? 'Semana fechada' : 'Semana reaberta')
      invalidarOperacional(qc)
    },
    onError: toast.erro,
  })
}

/** Aprova ou rejeita jornadas e vales, atualizando tudo que depende deles. */
export function useDecisao(recurso: 'jornadas' | 'vales') {
  const qc = useQueryClient()
  const toast = useToast()
  return useMutation({
    mutationFn: ({ id, status }: { id: number; status: Exclude<Status, 'PENDENTE'> }) =>
      api.patch<Jornada | Vale>(`/${recurso}/${id}/status`, { status }),
    onSuccess: (_, v) => {
      toast.ok(v.status === 'APROVADO' ? 'Aprovado' : 'Rejeitado')
      invalidarOperacional(qc)
    },
    onError: toast.erro,
  })
}

export function invalidarOperacional(qc: ReturnType<typeof useQueryClient>) {
  ;['jornadas', 'vales', 'folha', 'resumo-gestor', 'dashboard', 'faturamento', 'repasses'].forEach((k) => qc.invalidateQueries({ queryKey: [k] }))
}
