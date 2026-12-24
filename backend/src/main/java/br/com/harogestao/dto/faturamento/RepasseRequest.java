package br.com.harogestao.dto.faturamento;

import br.com.harogestao.domain.CanalVenda;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Período de vendas que a plataforma pagou e quanto caiu na conta. {@code dataRecebimento} nula é hoje.
 * {@code plataforma} precisa ser um canal de plataforma (iFood, 99 Food).
 */
public record RepasseRequest(
        @NotNull CanalVenda plataforma,
        @NotNull LocalDate inicio,
        @NotNull LocalDate fim,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal valorRecebido,
        LocalDate dataRecebimento,
        @Size(max = 500) String observacao) {
}
