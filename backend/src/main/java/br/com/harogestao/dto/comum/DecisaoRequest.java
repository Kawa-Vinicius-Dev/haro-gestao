package br.com.harogestao.dto.comum;

import br.com.harogestao.domain.StatusAprovacao;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

/** Decisão do gestor sobre um registro pendente. */
public record DecisaoRequest(@NotNull StatusAprovacao status) {

    @AssertTrue(message = "status deve ser APROVADO ou REJEITADO")
    public boolean isDecisaoValida() {
        return status != StatusAprovacao.PENDENTE;
    }

    public boolean aprovado() {
        return status == StatusAprovacao.APROVADO;
    }
}
