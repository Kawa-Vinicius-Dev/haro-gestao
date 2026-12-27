package br.com.harogestao.security;

import br.com.harogestao.config.SecurityConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/** Recusa tokens de usuários desativados, de empresas suspensas ou emitidos antes de uma troca de senha. */
@Component
@RequiredArgsConstructor
public class SessaoTokenValidator implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error REVOGADA =
            new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "Sessão encerrada", null);

    private final SessaoService sessaoService;

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        Number versao = jwt.getClaim(SecurityConfig.CLAIM_VERSAO);
        if (versao == null || jwt.getSubject() == null) {
            return OAuth2TokenValidatorResult.failure(REVOGADA);
        }
        long id;
        try {
            id = Long.parseLong(jwt.getSubject());
        } catch (NumberFormatException e) {
            return OAuth2TokenValidatorResult.failure(REVOGADA);
        }
        return sessaoService.valida(id, versao.intValue())
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(REVOGADA);
    }
}
