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

    @org.springframework.data.jpa.repository.Query("""
            select distinct l.categoria from Lancamento l
            where l.empresa.id = :empresaId and l.tipo = :tipo
            order by l.categoria
            """)
    List<String> buscarCategorias(Long empresaId, br.com.harogestao.domain.TipoLancamento tipo);

    List<Lancamento> findByEmpresaIdAndDataBetweenOrderByDataAsc(Long empresaId, LocalDate inicio, LocalDate fim);
}
