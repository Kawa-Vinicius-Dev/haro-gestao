package br.com.harogestao.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Item do estoque da loja. Todos os itens entram na contagem semanal; os marcados
 * com {@code contagemDiaria} também aparecem na contagem diária.
 * {@code quantidadeAtual} é sempre a contagem mais recente, diária ou semanal.
 */
@Entity
@Table(name = "item_estoque")
@Getter
@Setter
@NoArgsConstructor
public class ItemEstoque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, length = 20)
    private String unidade;

    @Column(name = "estoque_minimo", nullable = false, precision = 12, scale = 3)
    private BigDecimal estoqueMinimo;

    @Column(name = "custo_unitario", precision = 12, scale = 2)
    private BigDecimal custoUnitario;

    @Column(name = "contagem_diaria", nullable = false)
    private boolean contagemDiaria;

    @Column(name = "quantidade_atual", precision = 12, scale = 3)
    private BigDecimal quantidadeAtual;

    @Column(name = "quantidade_atualizada_em")
    private LocalDateTime quantidadeAtualizadaEm;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    public boolean abaixoDoMinimo() {
        return quantidadeAtual != null && quantidadeAtual.compareTo(estoqueMinimo) < 0;
    }
}
