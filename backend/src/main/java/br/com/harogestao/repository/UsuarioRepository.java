package br.com.harogestao.repository;

import br.com.harogestao.domain.Papel;
import br.com.harogestao.domain.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPapel(Papel papel);

    Optional<Usuario> findByIdAndEmpresaId(Long id, Long empresaId);

    List<Usuario> findByEmpresaIdOrderByNomeAsc(Long empresaId);

    List<Usuario> findByEmpresaIdAndPapelAndAtivoTrueOrderByNomeAsc(Long empresaId, Papel papel);
}
