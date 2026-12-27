package br.com.harogestao.repository;

import br.com.harogestao.domain.Papel;
import br.com.harogestao.domain.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByPapel(Papel papel);

    Optional<Usuario> findByIdAndEmpresaId(Long id, Long empresaId);

    List<Usuario> findByEmpresaIdOrderByNomeAsc(Long empresaId);

    List<Usuario> findByEmpresaIdAndPapelAndAtivoTrueOrderByNomeAsc(Long empresaId, Papel papel);

    @Query("""
            select new br.com.harogestao.repository.SituacaoUsuario(
                u.tokenVersao, u.ativo, coalesce(e.ativa, true))
            from Usuario u left join u.empresa e where u.id = :id
            """)
    Optional<SituacaoUsuario> buscarSituacao(Long id);
}
