package br.com.harogestao.dto.financeiro;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Visão financeira do período. O custo com motoboys vem automaticamente das
 * jornadas aprovadas, sem precisar ser lançado à mão.
 */
public record DashboardFinanceiroResponse(
        LocalDate inicio,
        LocalDate fim,
        BigDecimal receitas,
        BigDecimal despesasLancadas,
        BigDecimal custoMotoboys,
        BigDecimal despesasTotais,
        BigDecimal saldo,
        List<CategoriaValor> despesasPorCategoria,
        List<CategoriaValor> receitasPorCategoria,
        List<Dia> porDia,
        Comparativo periodoAnterior) {

    /** Mesmo número de dias, imediatamente antes do período consultado. */
    public record Comparativo(LocalDate inicio, LocalDate fim, BigDecimal receitas, BigDecimal despesas,
                              BigDecimal saldo) {
    }

    public record CategoriaValor(String categoria, BigDecimal valor) {
    }

    public record Dia(LocalDate data, BigDecimal receitas, BigDecimal despesas) {
    }
}
