package br.com.harogestao.dto.estoque;

import br.com.harogestao.domain.ContagemEstoque;
import br.com.harogestao.domain.ContagemEstoqueItem;
import br.com.harogestao.domain.TipoContagem;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

public record ContagemResumoResponse(Long id, TipoContagem tipo, LocalDateTime realizadaEm, String responsavel,
                                     int totalItens, long itensAbaixoDoMinimo, BigDecimal valorTotal) {

    public static ContagemResumoResponse from(ContagemEstoque c) {
        return new ContagemResumoResponse(c.getId(), c.getTipo(), c.getRealizadaEm(), c.getResponsavel().getNome(),
                c.getItens().size(),
                c.getItens().stream().filter(ContagemEstoqueItem::abaixoDoMinimo).count(),
                c.getItens().stream().map(ContagemEstoqueItem::valor).filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
    }
}
