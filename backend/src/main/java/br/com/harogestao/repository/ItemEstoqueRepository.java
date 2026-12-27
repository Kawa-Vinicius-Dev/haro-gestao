package br.com.harogestao.repository;

import br.com.harogestao.domain.ItemEstoque;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ItemEstoqueRepository extends JpaRepository<ItemEstoque, Long> {

    Optional<ItemEstoque> findByIdAndEmpresaIdAndAtivoTrue(Long id, Long empresaId);

    List<ItemEstoque> findByIdInAndEmpresaIdAndAtivoTrue(java.util.Collection<Long> ids, Long empresaId);

    List<ItemEstoque> findByEmpresaIdAndAtivoTrueOrderByNomeAsc(Long empresaId);

    boolean existsByEmpresaIdAndNomeIgnoreCaseAndAtivoTrue(Long empresaId, String nome);

    boolean existsByEmpresaIdAndNomeIgnoreCaseAndAtivoTrueAndIdNot(Long empresaId, String nome, Long id);
}
