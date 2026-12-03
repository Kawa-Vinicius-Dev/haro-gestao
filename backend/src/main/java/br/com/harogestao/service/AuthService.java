package br.com.harogestao.service;

import br.com.harogestao.domain.Usuario;
import br.com.harogestao.dto.auth.LoginRequest;
import br.com.harogestao.dto.auth.LoginResponse;
import br.com.harogestao.dto.usuario.UsuarioResponse;
import br.com.harogestao.repository.UsuarioRepository;
import br.com.harogestao.security.TokenService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(request.email().trim())
                .filter(u -> passwordEncoder.matches(request.senha(), u.getSenhaHash()))
                .orElseThrow(() -> new BadCredentialsException("credenciais inválidas"));

        boolean empresaInativa = usuario.getEmpresa() != null && !usuario.getEmpresa().isAtiva();
        if (!usuario.isAtivo() || empresaInativa) {
            // Mesma mensagem de credencial inválida para não revelar quais e-mails existem.
            throw new BadCredentialsException("usuário inativo");
        }

        TokenService.TokenGerado token = tokenService.gerar(usuario);
        return new LoginResponse(token.valor(), token.expiraEm(), UsuarioResponse.from(usuario));
    }
}
