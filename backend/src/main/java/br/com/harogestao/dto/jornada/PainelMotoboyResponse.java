package br.com.harogestao.dto.jornada;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Tela inicial do motoboy: o dia de hoje e o resumo da semana de pagamento. */
public record PainelMotoboyResponse(
        LocalDate hoje,
        JornadaResponse jornadaHoje,
        LocalDate inicioSemana,
        LocalDate fimSemana,
        LocalDate dataPagamento,
        BigDecimal ganhoSemana,
        int entregasSemana,
        long entregasTotalAteHoje) {
}
