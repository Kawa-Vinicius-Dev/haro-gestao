package br.com.harogestao.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class LoginThrottleTest {

    private Instant agora = Instant.parse("2027-01-07T13:00:00Z");
    private final Clock clock = new Clock() {
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return agora; }
    };
    private final LoginThrottle throttle = new LoginThrottle(clock);

    @Test
    void bloqueiaOEmailDepoisDeCincoFalhasELiberaAoFimDaJanela() {
        for (int i = 0; i < LoginThrottle.MAX_FALHAS_POR_EMAIL; i++) {
            assertThat(throttle.bloqueadoPor("a@h.com", "1.1.1.1")).isZero();
            throttle.registrarFalha("A@h.com ", "1.1.1.1");
        }
        assertThat(throttle.bloqueadoPor("a@h.com", "2.2.2.2")).isPositive();

        agora = agora.plus(LoginThrottle.JANELA).plusSeconds(1);
        assertThat(throttle.bloqueadoPor("a@h.com", "2.2.2.2")).isZero();
    }

    @Test
    void bloqueiaOIpQueTentaMuitosEmailsDiferentes() {
        for (int i = 0; i < LoginThrottle.MAX_FALHAS_POR_IP; i++) {
            throttle.registrarFalha("user" + i + "@h.com", "9.9.9.9");
        }
        assertThat(throttle.bloqueadoPor("novo@h.com", "9.9.9.9")).isPositive();
        assertThat(throttle.bloqueadoPor("novo@h.com", "8.8.8.8")).isZero();
    }

    @Test
    void loginCertoZeraAsFalhasDoEmail() {
        for (int i = 0; i < LoginThrottle.MAX_FALHAS_POR_EMAIL - 1; i++) {
            throttle.registrarFalha("a@h.com", "1.1.1.1");
        }
        throttle.registrarSucesso("a@h.com");
        throttle.registrarFalha("a@h.com", "1.1.1.1");
        assertThat(throttle.bloqueadoPor("a@h.com", "1.1.1.1")).isZero();
    }
}
