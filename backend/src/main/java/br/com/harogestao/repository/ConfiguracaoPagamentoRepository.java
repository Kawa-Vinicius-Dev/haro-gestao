package br.com.harogestao.repository;

import br.com.harogestao.domain.ConfiguracaoPagamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ConfiguracaoPagamentoRepository extends JpaRepository<ConfiguracaoPagamento, Long> {

    Optional<ConfiguracaoPagamento> findByEmpresaId(Long empresaId);
}
