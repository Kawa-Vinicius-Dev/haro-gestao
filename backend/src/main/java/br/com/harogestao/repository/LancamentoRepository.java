package br.com.harogestao.repository;

import br.com.harogestao.domain.Lancamento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LancamentoRepository extends JpaRepository<Lancamento, Long> {

    Optional<Lancamento> findByIdAndEmpresaId(Long id, Long empresaId);

    Page<Lancamento> findByEmpresaIdAndDataBetween(Long empresaId, LocalDate inicio, LocalDate fim, Pageable pageable);

    List<Lancamento> findByEmpresaIdAndDataBetweenOrderByDataAsc(Long empresaId, LocalDate inicio, LocalDate fim);
}
