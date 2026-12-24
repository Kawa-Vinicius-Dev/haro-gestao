package br.com.harogestao.repository;

import br.com.harogestao.domain.RepasseIfood;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RepasseIfoodRepository extends JpaRepository<RepasseIfood, Long> {

    /** Repasses cujo período encosta em [inicio, fim]. */
    @Query("""
            select r from RepasseIfood r
            join fetch r.lancadoPor left join fetch r.atualizadoPor
            where r.empresa.id = :empresaId and r.inicio <= :fim and r.fim >= :inicio
            order by r.inicio desc
            """)
    List<RepasseIfood> buscarSobrepostos(Long empresaId, LocalDate inicio, LocalDate fim);

    @Query("""
            select r from RepasseIfood r
            join fetch r.lancadoPor left join fetch r.atualizadoPor
            where r.id = :id and r.empresa.id = :empresaId
            """)
    Optional<RepasseIfood> buscar(Long id, Long empresaId);
}
