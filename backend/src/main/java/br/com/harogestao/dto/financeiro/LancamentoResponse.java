package br.com.harogestao.dto.financeiro;

import br.com.harogestao.domain.Lancamento;
import br.com.harogestao.domain.TipoLancamento;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LancamentoResponse(Long id, TipoLancamento tipo, String categoria, String descricao,
                                 BigDecimal valor, LocalDate data) {

    public static LancamentoResponse from(Lancamento l) {
        return new LancamentoResponse(l.getId(), l.getTipo(), l.getCategoria(), l.getDescricao(),
                l.getValor(), l.getData());
    }
}
