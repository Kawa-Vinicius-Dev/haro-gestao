package br.com.harogestao.service;

import br.com.harogestao.domain.Papel;
import br.com.harogestao.domain.Usuario;
import br.com.harogestao.dto.auth.LoginResponse;
import br.com.harogestao.dto.usuario.AlterarMinhaSenhaRequest;
import br.com.harogestao.dto.usuario.AlterarSenhaRequest;
import br.com.harogestao.dto.usuario.AtualizarUsuarioRequest;
import br.com.harogestao.dto.usuario.CriarUsuarioRequest;
import br.com.harogestao.exception.BusinessRuleException;
import br.com.harogestao.exception.ConflictException;
import br.com.harogestao.repository.EmpresaRepository;
import br.com.harogestao.repository.UsuarioRepository;
import br.com.harogestao.security.SessaoService;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock UsuarioRepository usuarioRepository;
    @Mock EmpresaRepository empresaRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock UsuarioAutenticadoProvider autenticado;
    @Mock SessaoService sessaoService;
    @Mock AuthService authService;

    UsuarioService service() {
        return new UsuarioService(usuarioRepository, empresaRepository, passwordEncoder, autenticado,
                sessaoService, authService, CLOCK);
    }

    @Test
    void gestorCriaMotoboyComSenhaCriptografadaEEmailNormalizado() {
        when(autenticado.atual()).thenReturn(logado(usuario(20L, "Gestor", Papel.GESTOR)));
        when(passwordEncoder.encode("segredo1")).thenReturn("$2a$hash");
        when(usuarioRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var r = service().criar(new CriarUsuarioRequest("João", " Joao@Haro.com ", "(11) 98888-7777", "segredo1", Papel.MOTOBOY));

        assertThat(r.email()).isEqualTo("joao@haro.com");
        assertThat(r.telefone()).isEqualTo("11988887777");
        assertThat(r.papel()).isEqualTo(Papel.MOTOBOY);
    }

    @Test
    void gestorNaoCriaOutroGestor() {
        when(autenticado.atual()).thenReturn(logado(usuario(20L, "Gestor", Papel.GESTOR)));

        assertThatThrownBy(() -> service().criar(new CriarUsuarioRequest("X", "x@h.com", null, "segredo1", Papel.GESTOR)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void ninguemCriaDonoPorAqui() {
        when(autenticado.atual()).thenReturn(logado(usuario(30L, "Dono", Papel.DONO)));

        assertThatThrownBy(() -> service().criar(new CriarUsuarioRequest("X", "x@h.com", null, "segredo1", Papel.DONO)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void emailRepetidoDaConflito() {
        when(autenticado.atual()).thenReturn(logado(usuario(30L, "Dono", Papel.DONO)));
        when(usuarioRepository.existsByEmailIgnoreCase("x@h.com")).thenReturn(true);

        assertThatThrownBy(() -> service().criar(new CriarUsuarioRequest("X", "x@h.com", null, "segredo1", Papel.GESTOR)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void buscarMotoboyRecusaUsuarioQueNaoEMotoboy() {
        Usuario gestor = usuario(20L, "Gestor", Papel.GESTOR);
        when(usuarioRepository.findByIdAndEmpresaId(20L, EMPRESA_ID)).thenReturn(Optional.of(gestor));

        assertThatThrownBy(() -> service().buscarMotoboy(EMPRESA_ID, 20L)).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void trocarAPropriaSenhaExigeASenhaAtualCorreta() {
        Usuario motoboy = usuario(10L, "João", Papel.MOTOBOY);
        when(autenticado.atual()).thenReturn(logado(motoboy));
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(motoboy));
        when(passwordEncoder.matches("errada", motoboy.getSenhaHash())).thenReturn(false);

        assertThatThrownBy(() -> service().alterarMinhaSenha(new AlterarMinhaSenhaRequest("errada", "nova123")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("senha atual");
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void trocarAPropriaSenhaRevogaSessoesEDevolveTokenNovo() {
        Usuario motoboy = usuario(10L, "João", Papel.MOTOBOY);
        int versaoAntes = motoboy.getTokenVersao();
        when(autenticado.atual()).thenReturn(logado(motoboy));
        when(usuarioRepository.findById(10L)).thenReturn(Optional.of(motoboy));
        when(passwordEncoder.matches("antiga1", motoboy.getSenhaHash())).thenReturn(true);
        when(passwordEncoder.encode("nova123")).thenReturn("$2a$novo");
        LoginResponse novo = new LoginResponse("token", null, null);
        when(authService.emitir(motoboy)).thenReturn(novo);

        assertThat(service().alterarMinhaSenha(new AlterarMinhaSenhaRequest("antiga1", "nova123"))).isSameAs(novo);
        assertThat(motoboy.getSenhaHash()).isEqualTo("$2a$novo");
        assertThat(motoboy.getTokenVersao()).isEqualTo(versaoAntes + 1);
        verify(sessaoService).invalidar(10L);
    }

    @Test
    void gestorNaoUsaRedefinicaoParaAPropriaSenha() {
        when(autenticado.atual()).thenReturn(logado(usuario(20L, "Gestor", Papel.GESTOR)));

        assertThatThrownBy(() -> service().alterarSenha(20L, new AlterarSenhaRequest("nova123")))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void desativarUsuarioDerrubaAsSessoesDele() {
        Usuario motoboy = usuario(10L, "João", Papel.MOTOBOY);
        when(autenticado.atual()).thenReturn(logado(usuario(20L, "Gestor", Papel.GESTOR)));
        when(usuarioRepository.findByIdAndEmpresaId(10L, EMPRESA_ID)).thenReturn(Optional.of(motoboy));

        var r = service().atualizar(10L, new AtualizarUsuarioRequest("João", "", false));

        assertThat(r.ativo()).isFalse();
        assertThat(r.telefone()).isNull();
        assertThat(motoboy.getTokenVersao()).isEqualTo(1);
        verify(sessaoService).invalidar(10L);
    }
}
