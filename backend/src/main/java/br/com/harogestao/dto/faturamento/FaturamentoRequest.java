package br.com.harogestao.dto.faturamento;

import br.com.harogestao.domain.CanalVenda;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Map;

/** Bruto do dia por canal. {@code data} nula significa hoje. */
public record FaturamentoRequest(
        LocalDate data,
        @NotEmpty Map<@NotNull CanalVenda, @NotNull @Valid VendaCanalDto> canais,
        @Size(max = 500) String observacao) {
}
