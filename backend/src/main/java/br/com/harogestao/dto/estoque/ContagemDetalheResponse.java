package br.com.harogestao.dto.estoque;

import br.com.harogestao.domain.TipoContagem;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Contagem com as quantidades de cada item e a variação em relação à contagem
 * anterior do mesmo tipo (positiva = entrou reposição; negativa = consumo).
 */
public record ContagemDetalheResponse(
        Long id,
        TipoContagem tipo,
        LocalDateTime realizadaEm,
        String responsavel,
        String observacao,
        LocalDateTime contagemAnteriorEm,
        List<Linha> itens,
        long itensAbaixoDoMinimo,
        BigDecimal valorTotal) {

    public record Linha(Long itemId, String nome, String unidade, BigDecimal estoqueMinimo, BigDecimal quantidade,
                        BigDecimal quantidadeAnterior, BigDecimal variacao, boolean abaixoDoMinimo,
                        BigDecimal custoUnitario, BigDecimal valor) {
    }
}
