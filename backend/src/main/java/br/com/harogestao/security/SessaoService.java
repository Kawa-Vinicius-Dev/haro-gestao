package br.com.harogestao.security;

import br.com.harogestao.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Diz se a sessão de um token ainda vale: usuário ativo, empresa ativa e mesma versão de token.
 * O resultado fica em cache por alguns segundos para não consultar o banco a cada requisição;
 * alterações feitas por esta instância limpam o cache na hora com {@link #invalidar(Long)}.
 */
@Service
@RequiredArgsConstructor
public class SessaoService {

    static final Duration TTL = Duration.ofSeconds(30);

    private final UsuarioRepository usuarioRepository;
    private final Clock clock;
    private final Map<Long, Entrada> cache = new ConcurrentHashMap<>();

    public boolean valida(Long usuarioId, int versaoDoToken) {
        Instant agora = clock.instant();
        Entrada entrada = cache.get(usuarioId);
        if (entrada == null || entrada.expiraEm().isBefore(agora)) {
            entrada = usuarioRepository.buscarSituacao(usuarioId)
                    .map(s -> new Entrada(s.tokenVersao(), s.ativo() && s.empresaAtiva(), agora.plus(TTL)))
                    .orElse(new Entrada(-1, false, agora.plus(TTL)));
            cache.put(usuarioId, entrada);
        }
        return entrada.ativo() && entrada.versao() == versaoDoToken;
    }

    public void invalidar(Long usuarioId) {
        cache.remove(usuarioId);
    }

    private record Entrada(int versao, boolean ativo, Instant expiraEm) {
    }
}
