import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api } from './client'
import type { ConfiguracaoPagamento, Jornada, Status, Usuario, Vale } from './types'
import { useToast } from '@/components/toast'

export const useMotoboys = () =>
  useQuery({ queryKey: ['motoboys'], queryFn: () => api.get<Usuario[]>('/usuarios/motoboys') })

export const useConfigPagamento = () =>
  useQuery({ queryKey: ['config-pagamento'], queryFn: () => api.get<ConfiguracaoPagamento>('/configuracao-pagamento') })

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
  ;['jornadas', 'vales', 'folha', 'resumo-gestor', 'dashboard'].forEach((k) => qc.invalidateQueries({ queryKey: [k] }))
}
