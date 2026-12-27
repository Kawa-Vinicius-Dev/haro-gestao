package br.com.harogestao.security;

import br.com.harogestao.config.SecurityConfig;
import br.com.harogestao.domain.Papel;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class UsuarioAutenticadoProvider {

    public UsuarioAutenticado atual() {
        if (!(SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken token)) {
            throw new AuthenticationCredentialsNotFoundException("Usuário não autenticado");
        }
        Jwt jwt = token.getToken();
        Number empresa = jwt.getClaim(SecurityConfig.CLAIM_EMPRESA);
        return new UsuarioAutenticado(
                Long.valueOf(jwt.getSubject()),
                empresa == null ? null : empresa.longValue(),
                Papel.valueOf(jwt.getClaimAsString(SecurityConfig.CLAIM_PAPEL)));
    }
}
