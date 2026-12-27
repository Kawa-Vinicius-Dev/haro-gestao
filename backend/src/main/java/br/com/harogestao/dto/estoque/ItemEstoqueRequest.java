package br.com.harogestao.dto.estoque;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Todo item entra na contagem semanal; {@code contagemDiaria} o inclui também na diária. */
public record ItemEstoqueRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Size(max = 20) String unidade,
        @NotNull @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal estoqueMinimo,
        @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal custoUnitario,
        boolean contagemDiaria) {
}
