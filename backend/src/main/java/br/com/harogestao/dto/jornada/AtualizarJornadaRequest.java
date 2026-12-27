package br.com.harogestao.dto.jornada;

import br.com.harogestao.domain.TipoTurno;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record AtualizarJornadaRequest(
        @NotEmpty Set<@NotNull TipoTurno> turnos,
        @NotNull @Min(0) @Max(500) Integer quantidadeEntregas,
        @Size(max = 500) String observacao) {
}
