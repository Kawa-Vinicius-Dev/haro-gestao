package br.com.harogestao.dto.empresa;

import br.com.harogestao.domain.Empresa;

import java.time.LocalDateTime;

public record EmpresaResponse(Long id, String nome, boolean ativa, LocalDateTime criadoEm) {

    public static EmpresaResponse from(Empresa e) {
        return new EmpresaResponse(e.getId(), e.getNome(), e.isAtiva(), e.getCriadoEm());
    }
}
