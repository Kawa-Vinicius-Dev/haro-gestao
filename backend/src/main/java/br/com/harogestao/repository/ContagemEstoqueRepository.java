package br.com.harogestao.repository;

import br.com.harogestao.domain.ContagemEstoque;
import br.com.harogestao.domain.TipoContagem;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ContagemEstoqueRepository extends JpaRepository<ContagemEstoque, Long> {

    Optional<ContagemEstoque> findByIdAndEmpresaId(Long id, Long empresaId);

    @Query("""
            select c from ContagemEstoque c join fetch c.responsavel
            where c.empresa.id = :empresaId
              and (:tipo is null or c.tipo = :tipo)
              and c.realizadaEm >= :de and c.realizadaEm < :ate
            order by c.realizadaEm desc
            """)
    List<ContagemEstoque> buscar(Long empresaId, TipoContagem tipo, LocalDateTime de, LocalDateTime ate);

    /** Contagem do mesmo tipo imediatamente anterior a um momento, para calcular variação. */
    @Query("""
            select c from ContagemEstoque c
            where c.empresa.id = :empresaId and c.tipo = :tipo and c.realizadaEm < :antesDe
            order by c.realizadaEm desc
            """)
    List<ContagemEstoque> buscarAnteriores(Long empresaId, TipoContagem tipo, LocalDateTime antesDe, Limit limit);

    Optional<ContagemEstoque> findFirstByEmpresaIdAndTipoOrderByRealizadaEmDesc(Long empresaId, TipoContagem tipo);
}
