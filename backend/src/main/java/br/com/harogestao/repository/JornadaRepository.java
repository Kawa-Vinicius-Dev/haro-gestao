package br.com.harogestao.repository;

import br.com.harogestao.domain.Jornada;
import br.com.harogestao.domain.StatusAprovacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface JornadaRepository extends JpaRepository<Jornada, Long> {

    Optional<Jornada> findByIdAndEmpresaId(Long id, Long empresaId);

    Optional<Jornada> findByMotoboyIdAndData(Long motoboyId, LocalDate data);

    boolean existsByMotoboyIdAndData(Long motoboyId, LocalDate data);

    @Query("""
            select j from Jornada j join fetch j.motoboy
            where j.empresa.id = :empresaId and j.data between :inicio and :fim
            order by j.motoboy.nome, j.data
            """)
    List<Jornada> buscarPorPeriodo(Long empresaId, LocalDate inicio, LocalDate fim);

    @Query("""
            select j from Jornada j join fetch j.motoboy
            where j.empresa.id = :empresaId and j.status = :status
            order by j.data, j.motoboy.nome
            """)
    List<Jornada> buscarPorStatus(Long empresaId, StatusAprovacao status);

    long countByEmpresaIdAndStatus(Long empresaId, StatusAprovacao status);

    @Query("select count(j) from Jornada j where j.empresa.id = :empresaId and j.status = :status and j.data between :inicio and :fim")
    long contarPorStatusNoPeriodo(Long empresaId, StatusAprovacao status, LocalDate inicio, LocalDate fim);

    List<Jornada> findByMotoboyIdAndDataBetweenOrderByDataAsc(Long motoboyId, LocalDate inicio, LocalDate fim);

    /** Entregas acumuladas, ignorando jornadas rejeitadas. */
    @Query("""
            select coalesce(sum(j.quantidadeEntregas), 0) from Jornada j
            where j.motoboy.id = :motoboyId and j.data <= :ate
              and j.status <> br.com.harogestao.domain.StatusAprovacao.REJEITADO
            """)
    long somarEntregasAte(Long motoboyId, LocalDate ate);
}
