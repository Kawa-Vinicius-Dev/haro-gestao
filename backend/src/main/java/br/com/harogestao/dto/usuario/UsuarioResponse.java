package br.com.harogestao.dto.usuario;

import br.com.harogestao.domain.Papel;
import br.com.harogestao.domain.Usuario;

public record UsuarioResponse(Long id, String nome, String email, String telefone, Papel papel, boolean ativo,
                              Long empresaId, String empresaNome) {

    public static UsuarioResponse from(Usuario u) {
        return new UsuarioResponse(u.getId(), u.getNome(), u.getEmail(), u.getTelefone(), u.getPapel(), u.isAtivo(),
                u.getEmpresa() == null ? null : u.getEmpresa().getId(),
                u.getEmpresa() == null ? null : u.getEmpresa().getNome());
    }
}
