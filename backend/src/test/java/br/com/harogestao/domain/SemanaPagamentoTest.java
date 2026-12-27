package br.com.harogestao.domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class SemanaPagamentoTest {

    @ParameterizedTest(name = "{0} pertence à semana {1} a {2}")
    @CsvSource({
            "2027-01-07, 2027-01-07, 2027-01-13", // quinta: abre a semana
            "2027-01-10, 2027-01-07, 2027-01-13", // domingo
            "2027-01-13, 2027-01-07, 2027-01-13", // quarta: fecha a semana
            "2027-01-14, 2027-01-14, 2027-01-20"  // quinta seguinte: nova semana
    })
    void semanaVaiDeQuintaAQuarta(LocalDate data, LocalDate inicio, LocalDate fim) {
        SemanaPagamento semana = SemanaPagamento.contendo(data);

        assertThat(semana.inicio()).isEqualTo(inicio);
        assertThat(semana.fim()).isEqualTo(fim);
        assertThat(semana.dataPagamento()).isEqualTo(fim.plusDays(1));
        assertThat(semana.contem(data)).isTrue();
    }
}
