package br.com.harogestao.dto.estoque;

import br.com.harogestao.domain.TipoContagem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

public record ContagemRequest(
        @NotNull TipoContagem tipo,
        @Size(max = 500) String observacao,
        @NotEmpty List<@Valid @NotNull Item> itens) {

    public record Item(@NotNull Long itemId,
                       @NotNull @DecimalMin("0") @Digits(integer = 9, fraction = 3) BigDecimal quantidade) {
    }

    @AssertTrue(message = "o mesmo item aparece mais de uma vez")
    public boolean isSemItensRepetidos() {
        return itens == null || itens.stream().filter(Objects::nonNull).map(Item::itemId).distinct().count()
                == itens.stream().filter(Objects::nonNull).count();
    }
}
