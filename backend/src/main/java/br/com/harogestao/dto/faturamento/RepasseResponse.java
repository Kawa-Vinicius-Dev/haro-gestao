package br.com.harogestao.dto.faturamento;

import br.com.harogestao.domain.CanalVenda;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Repasse com a taxa calculada: {@code taxa = bruto - valorRecebido}, onde bruto é o faturamento do
 * canal da plataforma no período. {@code diasSemFaturamento} avisa que o bruto pode estar incompleto.
 */
public record RepasseResponse(
        Long id,
        CanalVenda plataforma,
        LocalDate inicio,
        LocalDate fim,
        BigDecimal bruto,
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
