package br.com.harogestao.security;

import br.com.harogestao.domain.Papel;
import br.com.harogestao.exception.BusinessRuleException;

/** Dados do usuário logado, extraídos do token. */
public record UsuarioAutenticado(Long id, Long empresaId, Papel papel) {

    /** Empresa (tenant) do usuário. Super admin não tem empresa e não acessa dados operacionais. */
    public Long empresaIdObrigatoria() {
        if (empresaId == null) {
            throw new BusinessRuleException("Este usuário não pertence a nenhuma empresa");
        }
        return empresaId;
    }

    /** Gestor ou dono: o dono tem acesso a todas as funções operacionais do gestor. */
    public boolean gerencia() {
        return papel == Papel.GESTOR || papel == Papel.DONO;
    }

    public boolean is(Papel outro) {
        return papel == outro;
    }
}
