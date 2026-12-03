package br.com.harogestao.service;

import br.com.harogestao.domain.Papel;
import br.com.harogestao.domain.Usuario;
import br.com.harogestao.dto.usuario.CriarUsuarioRequest;
import br.com.harogestao.exception.BusinessRuleException;
import br.com.harogestao.exception.ConflictException;
import br.com.harogestao.repository.EmpresaRepository;
import br.com.harogestao.repository.UsuarioRepository;
import br.com.harogestao.security.UsuarioAutenticadoProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static br.com.harogestao.service.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock UsuarioRepository usuarioRepository;
    @Mock EmpresaRepository empresaRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock UsuarioAutenticadoProvider autenticado;

    UsuarioService service() {
        return new UsuarioService(usuarioRepository, empresaRepository, passwordEncoder, autenticado, CLOCK);
    }

    @Test
    void gestorCriaMotoboyComSenhaCriptografadaEEmailNormalizado() {
        when(autenticado.atual()).thenReturn(logado(usuario(20L, "Gestor", Papel.GESTOR)));
        when(passwordEncoder.encode("segredo1")).thenReturn("$2a$hash");
        when(usuarioRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var r = service().criar(new CriarUsuarioRequest("João", " Joao@Haro.com ", "segredo1", Papel.MOTOBOY));

        assertThat(r.email()).isEqualTo("joao@haro.com");
        assertThat(r.papel()).isEqualTo(Papel.MOTOBOY);
    }

    @Test
    void gestorNaoCriaOutroGestor() {
        when(autenticado.atual()).thenReturn(logado(usuario(20L, "Gestor", Papel.GESTOR)));

        assertThatThrownBy(() -> service().criar(new CriarUsuarioRequest("X", "x@h.com", "segredo1", Papel.GESTOR)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void ninguemCriaDonoPorAqui() {
        when(autenticado.atual()).thenReturn(logado(usuario(30L, "Dono", Papel.DONO)));

        assertThatThrownBy(() -> service().criar(new CriarUsuarioRequest("X", "x@h.com", "segredo1", Papel.DONO)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void emailRepetidoDaConflito() {
        when(autenticado.atual()).thenReturn(logado(usuario(30L, "Dono", Papel.DONO)));
        when(usuarioRepository.existsByEmailIgnoreCase("x@h.com")).thenReturn(true);

        assertThatThrownBy(() -> service().criar(new CriarUsuarioRequest("X", "x@h.com", "segredo1", Papel.GESTOR)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void buscarMotoboyRecusaUsuarioQueNaoEMotoboy() {
        Usuario gestor = usuario(20L, "Gestor", Papel.GESTOR);
        when(usuarioRepository.findByIdAndEmpresaId(20L, EMPRESA_ID)).thenReturn(Optional.of(gestor));

        assertThatThrownBy(() -> service().buscarMotoboy(EMPRESA_ID, 20L)).isInstanceOf(BusinessRuleException.class);
    }
}
