package br.com.harogestao.dto.faturamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Repasse com a taxa calculada: {@code taxa = brutoIfood - valorRecebido}.
 * {@code diasSemFaturamento} avisa quando o bruto do período está incompleto e a taxa pode estar errada.
 */
public record RepasseIfoodResponse(
        Long id,
        LocalDate inicio,
        LocalDate fim,
        BigDecimal brutoIfood,
        BigDecimal valorRecebido,
        BigDecimal taxa,
        BigDecimal percentualTaxa,
        LocalDate dataRecebimento,
        String observacao,
        int diasSemFaturamento,
        String lancadoPor,
        LocalDateTime lancadoEm,
        String atualizadoPor,
        LocalDateTime atualizadoEm,
        boolean editavel) {
}
