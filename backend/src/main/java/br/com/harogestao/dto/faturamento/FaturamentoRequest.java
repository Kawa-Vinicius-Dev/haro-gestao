package br.com.harogestao.dto.faturamento;

import br.com.harogestao.domain.CanalVenda;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/** Valor bruto do dia por canal. {@code data} nula significa hoje. */
public record FaturamentoRequest(
        LocalDate data,
        @NotEmpty Map<@NotNull CanalVenda, @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal> canais,
        @Size(max = 500) String observacao) {
}
