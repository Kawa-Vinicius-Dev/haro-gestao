package br.com.harogestao.security;

import br.com.harogestao.repository.SituacaoUsuario;
import br.com.harogestao.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SessaoServiceTest {

    @Mock UsuarioRepository usuarioRepository;
    private final Clock clock = Clock.fixed(Instant.parse("2027-01-07T13:00:00Z"), ZoneOffset.UTC);

    @Test
    void aceitaVersaoAtualEUsaCache() {
        when(usuarioRepository.buscarSituacao(1L)).thenReturn(Optional.of(new SituacaoUsuario(2, true, true)));
        SessaoService sessao = new SessaoService(usuarioRepository, clock);

        assertThat(sessao.valida(1L, 2)).isTrue();
        assertThat(sessao.valida(1L, 2)).isTrue();
        verify(usuarioRepository, times(1)).buscarSituacao(1L);
    }

    @Test
    void recusaTokenAntigoUsuarioInativoEmpresaSuspensaOuInexistente() {
        when(usuarioRepository.buscarSituacao(1L)).thenReturn(Optional.of(new SituacaoUsuario(3, true, true)));
        when(usuarioRepository.buscarSituacao(2L)).thenReturn(Optional.of(new SituacaoUsuario(0, false, true)));
        when(usuarioRepository.buscarSituacao(3L)).thenReturn(Optional.of(new SituacaoUsuario(0, true, false)));
        when(usuarioRepository.buscarSituacao(4L)).thenReturn(Optional.empty());
        SessaoService sessao = new SessaoService(usuarioRepository, clock);

        assertThat(sessao.valida(1L, 2)).isFalse();
        assertThat(sessao.valida(2L, 0)).isFalse();
        assertThat(sessao.valida(3L, 0)).isFalse();
        assertThat(sessao.valida(4L, 0)).isFalse();
    }

    @Test
    void invalidarForcaNovaConsulta() {
        when(usuarioRepository.buscarSituacao(1L))
                .thenReturn(Optional.of(new SituacaoUsuario(0, true, true)))
                .thenReturn(Optional.of(new SituacaoUsuario(1, true, true)));
        SessaoService sessao = new SessaoService(usuarioRepository, clock);

        assertThat(sessao.valida(1L, 0)).isTrue();
        sessao.invalidar(1L);
        assertThat(sessao.valida(1L, 0)).isFalse();
    }
}
