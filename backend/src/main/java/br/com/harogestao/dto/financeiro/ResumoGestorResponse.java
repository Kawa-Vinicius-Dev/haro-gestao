package br.com.harogestao.dto.financeiro;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Cálculos rápidos da tela inicial do gestor. */
public record ResumoGestorResponse(
        LocalDate hoje,
        LocalDate inicioSemana,
        LocalDate fimSemana,
        BigDecimal custoMotoboysHoje,
        BigDecimal custoMotoboysSemana,
        BigDecimal valesSemana,
        long jornadasPendentes,
        long valesPendentes,
        long itensAbaixoDoMinimo,
        /** Nulo enquanto o faturamento de hoje não foi lançado. */
        BigDecimal faturamentoHoje,
        boolean faturamentoOntemLancado,
        BigDecimal faturamentoMes) {
}
