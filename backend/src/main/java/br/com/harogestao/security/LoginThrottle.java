package br.com.harogestao.security;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limita tentativas de login com senha errada, por e-mail e por IP, para frear força bruta.
 * Em memória: suficiente para uma instância da API; com várias instâncias, mover para Redis.
 */
@Component
@RequiredArgsConstructor
public class LoginThrottle {

    static final int MAX_FALHAS_POR_EMAIL = 5;
    static final int MAX_FALHAS_POR_IP = 20;
    static final Duration JANELA = Duration.ofMinutes(15);

    private final Clock clock;
    private final Map<String, Falhas> falhas = new ConcurrentHashMap<>();

    /** Segundos até poder tentar de novo, ou 0 se estiver liberado. */
    public long bloqueadoPor(String email, String ip) {
        Instant agora = clock.instant();
        return Math.max(restante(chaveEmail(email), MAX_FALHAS_POR_EMAIL, agora),
                restante(chaveIp(ip), MAX_FALHAS_POR_IP, agora));
    }

    public void registrarFalha(String email, String ip) {
        Instant agora = clock.instant();
        incrementar(chaveEmail(email), agora);
        incrementar(chaveIp(ip), agora);
        if (falhas.size() > 10_000) {
            falhas.values().removeIf(f -> f.inicio().plus(JANELA).isBefore(agora));
        }
    }

    public void registrarSucesso(String email) {
        falhas.remove(chaveEmail(email));
    }

    private long restante(String chave, int max, Instant agora) {
        Falhas f = falhas.get(chave);
        if (f == null || f.quantidade() < max) {
            return 0;
        }
        Instant libera = f.inicio().plus(JANELA);
        return agora.isBefore(libera) ? Duration.between(agora, libera).toSeconds() + 1 : 0;
    }

    private void incrementar(String chave, Instant agora) {
        falhas.compute(chave, (k, f) -> f == null || f.inicio().plus(JANELA).isBefore(agora)
                ? new Falhas(1, agora)
                : new Falhas(f.quantidade() + 1, f.inicio()));
    }

    private static String chaveEmail(String email) {
        return "e:" + email.trim().toLowerCase();
    }

    private static String chaveIp(String ip) {
        return "i:" + ip;
    }

    private record Falhas(int quantidade, Instant inicio) {
    }
}
