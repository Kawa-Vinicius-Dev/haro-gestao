package br.com.harogestao.service;

import br.com.harogestao.config.SuperAdminProperties;
import br.com.harogestao.domain.Papel;
import br.com.harogestao.domain.Usuario;
import br.com.harogestao.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Cria o primeiro super admin a partir das variáveis de ambiente
 * SUPER_ADMIN_EMAIL e SUPER_ADMIN_PASSWORD, se ainda não existir nenhum.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SuperAdminBootstrap implements ApplicationRunner {

    private final SuperAdminProperties props;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuarioRepository.existsByPapel(Papel.SUPER_ADMIN)) {
            return;
        }
        if (!StringUtils.hasText(props.email()) || !StringUtils.hasText(props.password())) {
            log.warn("Nenhum super admin cadastrado. Defina SUPER_ADMIN_EMAIL e SUPER_ADMIN_PASSWORD para criar o primeiro.");
            return;
        }
        Usuario admin = new Usuario();
        admin.setNome(StringUtils.hasText(props.name()) ? props.name() : "Super Admin");
        admin.setEmail(props.email().trim().toLowerCase());
        admin.setSenhaHash(passwordEncoder.encode(props.password()));
        admin.setPapel(Papel.SUPER_ADMIN);
        admin.setCriadoEm(LocalDateTime.now(clock));
        usuarioRepository.save(admin);
        log.info("Super admin '{}' criado.", admin.getEmail());
    }
}
