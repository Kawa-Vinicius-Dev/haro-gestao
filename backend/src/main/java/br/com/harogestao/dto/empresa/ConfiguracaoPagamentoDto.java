package br.com.harogestao.dto.empresa;

import br.com.harogestao.domain.ConfiguracaoPagamento;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** Valores pagos por turno e por entrega. */
public record ConfiguracaoPagamentoDto(
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal valorManha,
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal valorTarde,
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal valorNoite,
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal valorPorEntrega) {

    public static ConfiguracaoPagamentoDto from(ConfiguracaoPagamento c) {
        return new ConfiguracaoPagamentoDto(c.getValorManha(), c.getValorTarde(), c.getValorNoite(), c.getValorPorEntrega());
    }
}
