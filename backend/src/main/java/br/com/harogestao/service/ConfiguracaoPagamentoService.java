package br.com.harogestao.service;

import br.com.harogestao.domain.ConfiguracaoPagamento;
import br.com.harogestao.dto.empresa.ConfiguracaoPagamentoDto;
import br.com.harogestao.exception.ResourceNotFoundException;
import br.com.harogestao.repository.ConfiguracaoPagamentoRepository;
import br.com.harogestao.security.UsuarioAutenticadoProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ConfiguracaoPagamentoService {

    private final ConfiguracaoPagamentoRepository repository;
    private final UsuarioAutenticadoProvider autenticado;
    private final Clock clock;

    @Transactional(readOnly = true)
    public ConfiguracaoPagamentoDto obter() {
        return ConfiguracaoPagamentoDto.from(buscar(autenticado.atual().empresaIdObrigatoria()));
    }

    /** Novos valores valem para registros futuros; jornadas já lançadas mantêm o valor da época. */
    @Transactional
    public ConfiguracaoPagamentoDto atualizar(ConfiguracaoPagamentoDto dto) {
        ConfiguracaoPagamento config = buscar(autenticado.atual().empresaIdObrigatoria());
        config.setValorManha(dto.valorManha());
        config.setValorTarde(dto.valorTarde());
        config.setValorNoite(dto.valorNoite());
        config.setValorPorEntrega(dto.valorPorEntrega());
        config.setAtualizadoEm(LocalDateTime.now(clock));
        return ConfiguracaoPagamentoDto.from(config);
    }

    @Transactional(readOnly = true)
    public ConfiguracaoPagamento buscar(Long empresaId) {
        return repository.findByEmpresaId(empresaId)
                .orElseThrow(() -> new ResourceNotFoundException("Configuração de pagamento da empresa", empresaId));
    }
}
