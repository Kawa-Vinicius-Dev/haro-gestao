package br.com.harogestao.domain;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

/**
 * Semana de pagamento dos motoboys: de quinta-feira a quarta-feira,
 * paga na quinta-feira seguinte.
 */
public record SemanaPagamento(LocalDate inicio, LocalDate fim) {

    public static SemanaPagamento contendo(LocalDate data) {
        LocalDate inicio = data.with(TemporalAdjusters.previousOrSame(DayOfWeek.THURSDAY));
        return new SemanaPagamento(inicio, inicio.plusDays(6));
    }

    public LocalDate dataPagamento() {
        return fim.plusDays(1);
    }

    public boolean contem(LocalDate data) {
        return !data.isBefore(inicio) && !data.isAfter(fim);
    }
}
