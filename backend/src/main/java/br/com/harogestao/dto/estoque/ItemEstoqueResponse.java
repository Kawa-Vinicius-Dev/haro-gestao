package br.com.harogestao.dto.estoque;

import br.com.harogestao.domain.ItemEstoque;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/** Item com a posição atual (última contagem). Usado também para pré-preencher as contagens. */
public record ItemEstoqueResponse(Long id, String nome, String unidade, BigDecimal estoqueMinimo,
                                  BigDecimal custoUnitario, boolean contagemDiaria,
                                  BigDecimal quantidadeAtual, LocalDateTime quantidadeAtualizadaEm,
                                  boolean abaixoDoMinimo, BigDecimal valorEmEstoque) {

    public static ItemEstoqueResponse from(ItemEstoque i) {
        BigDecimal valor = i.getQuantidadeAtual() == null || i.getCustoUnitario() == null
                ? null
                : i.getQuantidadeAtual().multiply(i.getCustoUnitario()).setScale(2, RoundingMode.HALF_UP);
        return new ItemEstoqueResponse(i.getId(), i.getNome(), i.getUnidade(), i.getEstoqueMinimo(),
                i.getCustoUnitario(), i.isContagemDiaria(), i.getQuantidadeAtual(), i.getQuantidadeAtualizadaEm(),
                i.abaixoDoMinimo(), valor);
    }
}
