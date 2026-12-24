package br.com.harogestao.dto.faturamento;

import br.com.harogestao.domain.CanalVenda;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Histórico de faturamento do período, com totais por canal e os dias (até ontem)
 * que ficaram sem lançamento.
 */
public record FaturamentoPeriodoResponse(
        LocalDate inicio,
        LocalDate fim,
        List<FaturamentoResponse> dias,
        Map<CanalVenda, BigDecimal> totalPorCanal,
        BigDecimal total,
        List<LocalDate> diasSemLancamento) {
}
