package br.com.harogestao.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Uma contagem de estoque (diária ou semanal), feita por um gestor em um momento. */
@Entity
@Table(name = "contagem_estoque")
@Getter
@Setter
@NoArgsConstructor
public class ContagemEstoque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoContagem tipo;

    @Column(name = "realizada_em", nullable = false)
    private LocalDateTime realizadaEm;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "responsavel_id", nullable = false)
    private Usuario responsavel;

    @Column(length = 500)
    private String observacao;

    @OneToMany(mappedBy = "contagem", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("itemNome ASC")
    private List<ContagemEstoqueItem> itens = new ArrayList<>();

    public void adicionar(ContagemEstoqueItem item) {
        item.setContagem(this);
        itens.add(item);
    }
}
