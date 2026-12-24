package br.com.harogestao.dto.vale;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** {@code motoboyId} e {@code data} só são considerados quando quem lança é o gestor. */
public record ValeRequest(
        Long motoboyId,
        LocalDate data,
        @NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal valor,
        @Size(max = 500) String observacao) {
}
