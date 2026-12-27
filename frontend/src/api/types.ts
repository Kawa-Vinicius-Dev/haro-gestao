export type Papel = 'SUPER_ADMIN' | 'DONO' | 'GESTOR' | 'MOTOBOY'
export type Status = 'PENDENTE' | 'APROVADO' | 'REJEITADO'
export type TipoTurno = 'MANHA' | 'TARDE' | 'NOITE'
export type TipoContagem = 'DIARIA' | 'SEMANAL'
export type TipoLancamento = 'RECEITA' | 'DESPESA'

export interface Usuario {
  id: number
  nome: string
  email: string
  telefone: string | null
  papel: Papel
  ativo: boolean
  empresaId: number | null
  empresaNome: string | null
}

export interface LoginResponse {
  token: string
  expiraEm: string
  usuario: Usuario
}

export interface ApiErrorBody {
  status: number
  message: string
  errors?: string[]
}

export interface ConfiguracaoPagamento {
  valorManha: number
  valorTarde: number
  valorNoite: number
  valorPorEntrega: number
}

export interface Jornada {
  id: number
  motoboyId: number
  motoboyNome: string
  data: string
  turnos: { tipo: TipoTurno; valor: number }[]
  quantidadeEntregas: number
  valorPorEntrega: number
  valorTurnos: number
  valorEntregas: number
  valorTotal: number
  status: Status
  observacao: string | null
}

export interface PainelMotoboy {
  hoje: string
  jornadaHoje: Jornada | null
  inicioSemana: string
  fimSemana: string
  dataPagamento: string
  ganhoSemana: number
  entregasSemana: number
  entregasTotalAteHoje: number
}

export interface GanhoMensal {
  ano: number
  mes: number
  diasTrabalhados: number
  entregas: number
  valorTurnos: number
  valorEntregas: number
  total: number
  jornadas: Jornada[]
}

export interface Vale {
  id: number
  motoboyId: number
  motoboyNome: string
  data: string
  valor: number
  observacao: string | null
  status: Status
}

export interface FolhaDia {
  jornadaId: number
  data: string
  turnos: Partial<Record<TipoTurno, number>>
  entregas: number
  valorEntregas: number
  total: number
  status: Status
}

export interface FolhaMotoboy {
  motoboyId: number
  nome: string
  dias: FolhaDia[]
  totalEntregas: number
  totalTurnos: number
  totalValorEntregas: number
  total: number
  totalVales: number
  diasPendentes: number
}

export interface FolhaSemanal {
  inicio: string
  fim: string
  dataPagamento: string
  motoboys: FolhaMotoboy[]
  totalEntregas: number
  totalVales: number
  totalGeral: number
  /** Nulo enquanto a semana estiver aberta. */
  fechamento: { fechadaEm: string; fechadaPor: string } | null
}

export interface ItemEstoque {
  id: number
  nome: string
  unidade: string
  estoqueMinimo: number
  custoUnitario: number | null
  contagemDiaria: boolean
  quantidadeAtual: number | null
  quantidadeAtualizadaEm: string | null
  abaixoDoMinimo: boolean
  valorEmEstoque: number | null
}

export interface ContagemResumo {
  id: number
  tipo: TipoContagem
  realizadaEm: string
  responsavel: string
  totalItens: number
  itensAbaixoDoMinimo: number
  valorTotal: number
}

export interface ContagemDetalhe {
  id: number
  tipo: TipoContagem
  realizadaEm: string
  responsavel: string
  observacao: string | null
  contagemAnteriorEm: string | null
  itens: {
    itemId: number
    nome: string
    unidade: string
    estoqueMinimo: number
    quantidade: number
    quantidadeAnterior: number | null
    variacao: number | null
    abaixoDoMinimo: boolean
    custoUnitario: number | null
    valor: number | null
  }[]
  itensAbaixoDoMinimo: number
  valorTotal: number
}

export interface ListaCompras {
  itens: {
    itemId: number
    nome: string
    unidade: string
    quantidadeAtual: number
    estoqueMinimo: number
    quantidadeSugerida: number
    custoEstimado: number | null
  }[]
  custoEstimado: number
}

export interface Lancamento {
  id: number
  tipo: TipoLancamento
  categoria: string
  descricao: string | null
  valor: number
  data: string
}

export interface Page<T> {
  content: T[]
  totalElements: number
  totalPages: number
  number: number
}

export interface CategoriaValor {
  categoria: string
  valor: number
}

export interface DashboardFinanceiro {
  inicio: string
  fim: string
  receitas: number
  despesasLancadas: number
  custoMotoboys: number
  despesasTotais: number
  saldo: number
  despesasPorCategoria: CategoriaValor[]
  receitasPorCategoria: CategoriaValor[]
  porDia: { data: string; receitas: number; despesas: number }[]
  periodoAnterior: { inicio: string; fim: string; receitas: number; despesas: number; saldo: number }
  /** Parte de `receitas` que veio do faturamento diário do gerente. */
  faturamento: number
  taxasPlataformas: number
  plataformasAReceber: number
  diasSemFaturamento: string[]
}

export interface ResumoGestor {
  hoje: string
  inicioSemana: string
  fimSemana: string
  custoMotoboysHoje: number
  custoMotoboysSemana: number
  valesSemana: number
  jornadasPendentes: number
  valesPendentes: number
  itensAbaixoDoMinimo: number
  faturamentoHoje: number | null
  faturamentoOntemLancado: boolean
  faturamentoMes: number
}

/**
 * Canais do faturamento, na ordem do cupom de fechamento ("Canais de venda").
 * `plataforma`: recebe repasse com desconto de taxa.
 */
export const CANAIS = [
  { canal: 'IFOOD', rotulo: 'iFood', plataforma: true },
  { canal: 'FOOD_99', rotulo: '99 Food', plataforma: true },
  { canal: 'TELEFONE', rotulo: 'Telefone e balcão', plataforma: false },
] as const
export type CanalVenda = (typeof CANAIS)[number]['canal']
export const PLATAFORMAS = CANAIS.filter((c) => c.plataforma)
export type Plataforma = (typeof PLATAFORMAS)[number]['canal']
export const rotuloCanal = (c: string) => CANAIS.find((x) => x.canal === c)?.rotulo ?? c

export interface VendaCanal {
  valor: number
  pedidos: number | null
}

/** Entregas do cupom x entregas lançadas no turno; `entregasLancadas` nulo = sem turno no dia. */
export interface ConferenciaEntregas {
  motoboyId: number
  nome: string
  entregasCupom: number
  entregasLancadas: number | null
  diferenca: number
}

export interface FaturamentoDia {
  id: number
  data: string
  canais: Partial<Record<CanalVenda, VendaCanal>>
  total: number
  pedidos: number | null
  /** Sobra (+) ou falta (-) do caixa. */
  diferencaCaixa: number | null
  conferencia: ConferenciaEntregas[]
  divergencias: number
  observacao: string | null
  lancadoPor: string
  lancadoEm: string
  atualizadoPor: string | null
  atualizadoEm: string | null
  editavel: boolean
}

export interface FaturamentoPeriodo {
  inicio: string
  fim: string
  dias: FaturamentoDia[]
  totalPorCanal: Record<CanalVenda, number>
  total: number
  totalPedidos: number | null
  diferencaCaixa: number
  diasComDivergencia: number
  diasSemLancamento: string[]
}

export interface Repasse {
  id: number
  plataforma: Plataforma
  inicio: string
  fim: string
  bruto: number
  valorRecebido: number
  taxa: number
  percentualTaxa: number | null
  dataRecebimento: string
  observacao: string | null
  diasSemFaturamento: number
  lancadoPor: string
  lancadoEm: string
  atualizadoPor: string | null
  atualizadoEm: string | null
  editavel: boolean
}

export interface Empresa {
  id: number
  nome: string
  ativa: boolean
  criadoEm: string
}
