package br.com.harogestao.dto.jornada;

import br.com.harogestao.domain.TipoTurno;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Set;

/**
 * Registro do dia de trabalho. O motoboy só registra o dia de hoje e para si mesmo,
 * então {@code motoboyId} e {@code data} são usados apenas quando quem lança é o gestor.
 */
public record RegistrarJornadaRequest(
        Long motoboyId,
        LocalDate data,
        @NotEmpty Set<@NotNull TipoTurno> turnos,
        @NotNull @Min(0) @Max(500) Integer quantidadeEntregas,
        @Size(max = 500) String observacao) {
}
