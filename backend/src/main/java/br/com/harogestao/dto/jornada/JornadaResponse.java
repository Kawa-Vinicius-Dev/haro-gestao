package br.com.harogestao.dto.jornada;

import br.com.harogestao.domain.Jornada;
import br.com.harogestao.domain.StatusAprovacao;
import br.com.harogestao.domain.TipoTurno;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public record JornadaResponse(Long id, Long motoboyId, String motoboyNome, LocalDate data,
                              List<TurnoValor> turnos, int quantidadeEntregas, BigDecimal valorPorEntrega,
                              BigDecimal valorTurnos, BigDecimal valorEntregas, BigDecimal valorTotal,
                              StatusAprovacao status, String observacao) {

    public record TurnoValor(TipoTurno tipo, BigDecimal valor) {
    }

    public static JornadaResponse from(Jornada j) {
        List<TurnoValor> turnos = j.getTurnos().entrySet().stream()
                .sorted(Comparator.comparing(e -> e.getKey().ordinal()))
                .map(e -> new TurnoValor(e.getKey(), e.getValue()))
                .toList();
        return new JornadaResponse(j.getId(), j.getMotoboy().getId(), j.getMotoboy().getNome(), j.getData(),
                turnos, j.getQuantidadeEntregas(), j.getValorPorEntrega(), j.valorTurnos(), j.valorEntregas(),
                j.valorTotal(), j.getStatus(), j.getObservacao());
    }
}
