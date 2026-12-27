package br.com.harogestao.repository;

import br.com.harogestao.domain.RepassePlataforma;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RepassePlataformaRepository extends JpaRepository<RepassePlataforma, Long> {

    /** Repasses de todas as plataformas cujo período encosta em [inicio, fim]. */
    @Query("""
            select r from RepassePlataforma r
            join fetch r.lancadoPor left join fetch r.atualizadoPor
            where r.empresa.id = :empresaId and r.inicio <= :fim and r.fim >= :inicio
            order by r.inicio desc
            """)
    List<RepassePlataforma> buscarSobrepostos(Long empresaId, LocalDate inicio, LocalDate fim);

    @Query("""
            select r from RepassePlataforma r
            join fetch r.lancadoPor left join fetch r.atualizadoPor
            where r.id = :id and r.empresa.id = :empresaId
            """)
    Optional<RepassePlataforma> buscar(Long id, Long empresaId);
}
