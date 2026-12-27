package br.com.harogestao.repository;

import br.com.harogestao.domain.FechamentoSemana;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Optional;

public interface FechamentoSemanaRepository extends JpaRepository<FechamentoSemana, Long> {

    @Query("select f from FechamentoSemana f join fetch f.fechadaPor where f.empresa.id = :empresaId and f.inicio = :inicio")
    Optional<FechamentoSemana> buscar(Long empresaId, LocalDate inicio);

    boolean existsByEmpresaIdAndInicio(Long empresaId, LocalDate inicio);
}
