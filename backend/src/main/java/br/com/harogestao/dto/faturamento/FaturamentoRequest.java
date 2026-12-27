package br.com.harogestao.dto.faturamento;

import br.com.harogestao.domain.CanalVenda;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Bruto do dia por canal. {@code data} nula significa hoje. {@code diferencaCaixa}: sobra (+) ou falta (-)
 * da conferência do cupom. {@code entregadores}: entregas por motoboy do cupom, opcional.
 */
public record FaturamentoRequest(
        LocalDate data,
        @NotEmpty Map<@NotNull CanalVenda, @NotNull @Valid VendaCanalDto> canais,
        @DecimalMin("-100000.00") @DecimalMax("100000.00") @Digits(integer = 6, fraction = 2) BigDecimal diferencaCaixa,
        @Size(max = 50) List<@NotNull @Valid EntregasCupomDto> entregadores,
        @Size(max = 500) String observacao) {
}
