package br.com.harogestao.dto.faturamento;

import br.com.harogestao.domain.VendaCanal;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/** Valor bruto e pedidos (opcional) de um canal, como no cupom de fechamento. */
public record VendaCanalDto(
        @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal valor,
        @PositiveOrZero @Max(100_000) Integer pedidos) {

    public static VendaCanalDto from(VendaCanal v) {
        return new VendaCanalDto(v.getValor(), v.getPedidos());
    }
}
