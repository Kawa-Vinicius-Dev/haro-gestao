package br.com.harogestao.service;

import br.com.harogestao.domain.ConfiguracaoPagamento;
import br.com.harogestao.domain.Empresa;
import br.com.harogestao.domain.Papel;
import br.com.harogestao.domain.Usuario;
import br.com.harogestao.dto.empresa.AtualizarEmpresaRequest;
import br.com.harogestao.dto.empresa.CriarEmpresaRequest;
import br.com.harogestao.dto.empresa.EmpresaResponse;
import br.com.harogestao.exception.ConflictException;
import br.com.harogestao.exception.ResourceNotFoundException;
import br.com.harogestao.repository.ConfiguracaoPagamentoRepository;
import br.com.harogestao.repository.EmpresaRepository;
import br.com.harogestao.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** Gestão das empresas clientes, feita apenas pelo super admin. */
@Service
@RequiredArgsConstructor
public class EmpresaService {

    static final BigDecimal VALOR_MANHA_PADRAO = new BigDecimal("60.00");
    static final BigDecimal VALOR_TARDE_PADRAO = new BigDecimal("45.00");
    static final BigDecimal VALOR_NOITE_PADRAO = new BigDecimal("70.00");
    static final BigDecimal VALOR_ENTREGA_PADRAO = new BigDecimal("1.00");

    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ConfiguracaoPagamentoRepository configuracaoRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<EmpresaResponse> listar() {
        return empresaRepository.findAll(Sort.by("nome")).stream().map(EmpresaResponse::from).toList();
    }

    @Transactional
    public EmpresaResponse criar(CriarEmpresaRequest request) {
        String email = request.donoEmail().trim().toLowerCase();
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Já existe um usuário com o e-mail " + email);
        }
        LocalDateTime agora = LocalDateTime.now(clock);

        Empresa empresa = new Empresa();
        empresa.setNome(request.nome().trim());
        empresa.setCriadoEm(agora);
        empresaRepository.save(empresa);

        Usuario dono = new Usuario();
        dono.setEmpresa(empresa);
        dono.setNome(request.donoNome().trim());
        dono.setEmail(email);
        dono.setSenhaHash(passwordEncoder.encode(request.donoSenha()));
        dono.setPapel(Papel.DONO);
        dono.setCriadoEm(agora);
        usuarioRepository.save(dono);

        ConfiguracaoPagamento config = new ConfiguracaoPagamento();
        config.setEmpresa(empresa);
        config.setValorManha(VALOR_MANHA_PADRAO);
        config.setValorTarde(VALOR_TARDE_PADRAO);
        config.setValorNoite(VALOR_NOITE_PADRAO);
        config.setValorPorEntrega(VALOR_ENTREGA_PADRAO);
        config.setAtualizadoEm(agora);
        configuracaoRepository.save(config);

        return EmpresaResponse.from(empresa);
    }

    @Transactional
    public EmpresaResponse atualizar(Long id, AtualizarEmpresaRequest request) {
        Empresa empresa = empresaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Empresa", id));
        empresa.setNome(request.nome().trim());
        empresa.setAtiva(request.ativa());
        return EmpresaResponse.from(empresa);
    }
}
