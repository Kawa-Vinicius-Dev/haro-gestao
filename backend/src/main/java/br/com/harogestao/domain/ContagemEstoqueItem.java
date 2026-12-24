package br.com.harogestao.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Quantidade de um item em uma contagem. Nome, unidade, mínimo e custo são
 * copiados do item para que o histórico não mude quando o item for editado.
 */
@Entity
@Table(name = "contagem_estoque_item")
@Getter
@Setter
@NoArgsConstructor
public class ContagemEstoqueItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contagem_id", nullable = false)
    private ContagemEstoque contagem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private ItemEstoque item;

    @Column(name = "item_nome", nullable = false, length = 120)
    private String itemNome;

    @Column(nullable = false, length = 20)
    private String unidade;

    @Column(name = "estoque_minimo", nullable = false, precision = 12, scale = 3)
    private BigDecimal estoqueMinimo;

    @Column(name = "custo_unitario", precision = 12, scale = 2)
    private BigDecimal custoUnitario;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal quantidade;

    public static ContagemEstoqueItem de(ItemEstoque item, BigDecimal quantidade) {
        ContagemEstoqueItem linha = new ContagemEstoqueItem();
        linha.setItem(item);
        linha.setItemNome(item.getNome());
        linha.setUnidade(item.getUnidade());
        linha.setEstoqueMinimo(item.getEstoqueMinimo());
        linha.setCustoUnitario(item.getCustoUnitario());
        linha.setQuantidade(quantidade);
        return linha;
    }

    public boolean abaixoDoMinimo() {
        return quantidade.compareTo(estoqueMinimo) < 0;
    }

    /** Valor em estoque (quantidade x custo), ou nulo se o item não tem custo cadastrado. */
    public BigDecimal valor() {
        return custoUnitario == null ? null : quantidade.multiply(custoUnitario).setScale(2, RoundingMode.HALF_UP);
    }
}
