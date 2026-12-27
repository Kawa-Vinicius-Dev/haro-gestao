package br.com.harogestao.dto.faturamento;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/** Entregas de um motoboy no dia, como no cupom de fechamento ("Entregadores"). */
public record EntregasCupomDto(@NotNull Long motoboyId, @NotNull @PositiveOrZero @Max(1000) Integer entregas) {
}
