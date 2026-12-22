package br.com.harogestao.dto.folha;

import br.com.harogestao.domain.StatusAprovacao;
import br.com.harogestao.domain.TipoTurno;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Folha de pagamento semanal dos motoboys (quinta a quarta). */
public record FolhaSemanalResponse(
        LocalDate inicio,
        LocalDate fim,
        LocalDate dataPagamento,
        List<FolhaMotoboy> motoboys,
        int totalEntregas,
        BigDecimal totalVales,
        BigDecimal totalGeral,
        Fechamento fechamento) {

    /** Nulo enquanto a semana estiver aberta. */
    public record Fechamento(java.time.LocalDateTime fechadaEm, String fechadaPor) {
    }

    public record FolhaMotoboy(Long motoboyId, String nome, List<FolhaDia> dias, int totalEntregas,
                               BigDecimal totalTurnos, BigDecimal totalValorEntregas, BigDecimal total,
                               BigDecimal totalVales, long diasPendentes) {
    }

    public record FolhaDia(Long jornadaId, LocalDate data, Map<TipoTurno, BigDecimal> turnos,
                           int entregas, BigDecimal valorEntregas, BigDecimal total, StatusAprovacao status) {
    }
}
