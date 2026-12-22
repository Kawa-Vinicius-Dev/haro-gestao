package br.com.harogestao.repository;

import br.com.harogestao.domain.StatusAprovacao;
import br.com.harogestao.domain.Vale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ValeRepository extends JpaRepository<Vale, Long> {

    Optional<Vale> findByIdAndEmpresaId(Long id, Long empresaId);

    @Query("""
            select v from Vale v join fetch v.motoboy
            where v.empresa.id = :empresaId and v.data between :inicio and :fim
            order by v.data, v.motoboy.nome
            """)
    List<Vale> buscarPorPeriodo(Long empresaId, LocalDate inicio, LocalDate fim);

    @Query("""
            select v from Vale v join fetch v.motoboy
            where v.empresa.id = :empresaId and v.status = :status
            order by v.data
            """)
    List<Vale> buscarPorStatus(Long empresaId, StatusAprovacao status);

    long countByEmpresaIdAndStatus(Long empresaId, StatusAprovacao status);

    @Query("select count(v) from Vale v where v.empresa.id = :empresaId and v.status = :status and v.data between :inicio and :fim")
    long contarPorStatusNoPeriodo(Long empresaId, StatusAprovacao status, LocalDate inicio, LocalDate fim);

    List<Vale> findByMotoboyIdAndDataBetweenOrderByDataDesc(Long motoboyId, LocalDate inicio, LocalDate fim);
}
