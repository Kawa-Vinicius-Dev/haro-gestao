package br.com.harogestao.service;

import br.com.harogestao.domain.Usuario;
import br.com.harogestao.dto.auth.LoginRequest;
import br.com.harogestao.dto.auth.LoginResponse;
import br.com.harogestao.dto.usuario.UsuarioResponse;
import br.com.harogestao.exception.TooManyRequestsException;
import br.com.harogestao.repository.UsuarioRepository;
import br.com.harogestao.security.LoginThrottle;
import br.com.harogestao.security.TokenService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final LoginThrottle throttle;
    /** Hash usado quando o e-mail não existe, para o tempo de resposta não revelar quais e-mails existem. */
    private final String hashFalso;

    public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
                       TokenService tokenService, LoginThrottle throttle) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.throttle = throttle;
        this.hashFalso = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request, String ip) {
        String email = request.email().trim();
        long espera = throttle.bloqueadoPor(email, ip);
        if (espera > 0) {
            throw new TooManyRequestsException(
                    "Muitas tentativas. Tente de novo em " + Math.max(1, espera / 60) + " min.", espera);
        }

        Optional<Usuario> encontrado = usuarioRepository.findByEmailIgnoreCase(email);
        boolean senhaConfere = passwordEncoder.matches(request.senha(),
                encontrado.map(Usuario::getSenhaHash).orElse(hashFalso));
        if (encontrado.isEmpty() || !senhaConfere) {
            throttle.registrarFalha(email, ip);
            throw new BadCredentialsException("credenciais inválidas");
        }

        Usuario usuario = encontrado.get();
        boolean empresaInativa = usuario.getEmpresa() != null && !usuario.getEmpresa().isAtiva();
        if (!usuario.isAtivo() || empresaInativa) {
            // Mesma mensagem de credencial inválida para não revelar quais e-mails existem.
            throw new BadCredentialsException("usuário inativo");
        }
        throttle.registrarSucesso(email);
        return emitir(usuario);
    }

    public LoginResponse emitir(Usuario usuario) {
        TokenService.TokenGerado token = tokenService.gerar(usuario);
        return new LoginResponse(token.valor(), token.expiraEm(), UsuarioResponse.from(usuario));
    }
}
