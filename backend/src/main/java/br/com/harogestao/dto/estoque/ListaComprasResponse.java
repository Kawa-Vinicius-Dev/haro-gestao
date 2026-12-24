package br.com.harogestao.dto.estoque;

import java.math.BigDecimal;
import java.util.List;

/** Itens abaixo do mínimo e quanto falta para chegar nele. */
public record ListaComprasResponse(List<Item> itens, BigDecimal custoEstimado) {

    public record Item(Long itemId, String nome, String unidade, BigDecimal quantidadeAtual,
                       BigDecimal estoqueMinimo, BigDecimal quantidadeSugerida, BigDecimal custoEstimado) {
    }
}
