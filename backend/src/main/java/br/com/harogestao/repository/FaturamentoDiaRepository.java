package br.com.harogestao.repository;

import br.com.harogestao.domain.FaturamentoDia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FaturamentoDiaRepository extends JpaRepository<FaturamentoDia, Long> {

    @Query("""
            select f from FaturamentoDia f
            join fetch f.lancadoPor left join fetch f.atualizadoPor
            where f.empresa.id = :empresaId and f.data between :inicio and :fim
            order by f.data desc
            """)
    List<FaturamentoDia> buscarPorPeriodo(Long empresaId, LocalDate inicio, LocalDate fim);

    @Query("""
            select f from FaturamentoDia f
            join fetch f.lancadoPor left join fetch f.atualizadoPor
            where f.id = :id and f.empresa.id = :empresaId
            """)
    Optional<FaturamentoDia> buscar(Long id, Long empresaId);

    /** Primeiro dia lançado: antes dele a empresa não usava o recurso, então não há "dia sem lançamento". */
    @Query("select min(f.data) from FaturamentoDia f where f.empresa.id = :empresaId")
    Optional<LocalDate> primeiroDia(Long empresaId);

    boolean existsByEmpresaIdAndData(Long empresaId, LocalDate data);
}
