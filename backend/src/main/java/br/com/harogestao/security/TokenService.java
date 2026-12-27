package br.com.harogestao.security;

import br.com.harogestao.config.JwtProperties;
import br.com.harogestao.config.SecurityConfig;
import br.com.harogestao.domain.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class TokenService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties props;
    private final Clock clock;

    public TokenGerado gerar(Usuario usuario) {
        Instant agora = clock.instant();
        Instant expira = agora.plus(props.expirationMinutes(), ChronoUnit.MINUTES);
        JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
                .issuer(props.issuer())
                .issuedAt(agora)
                .expiresAt(expira)
                .subject(String.valueOf(usuario.getId()))
                .claim(SecurityConfig.CLAIM_PAPEL, usuario.getPapel().name())
                .claim(SecurityConfig.CLAIM_NOME, usuario.getNome())
                .claim(SecurityConfig.CLAIM_VERSAO, usuario.getTokenVersao());
        if (usuario.getEmpresa() != null) {
            claims.claim(SecurityConfig.CLAIM_EMPRESA, usuario.getEmpresa().getId());
        }
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
        return new TokenGerado(token, expira);
    }

    public record TokenGerado(String valor, Instant expiraEm) {
    }
}
