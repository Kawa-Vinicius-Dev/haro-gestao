package br.com.harogestao.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;

/** Faturamento bruto de um dia, separado por canal de venda. Um por dia e empresa. */
@Entity
@Table(name = "faturamento_dia")
@Getter
@Setter
@NoArgsConstructor
public class FaturamentoDia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Column(nullable = false)
    private LocalDate data;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "faturamento_canal", joinColumns = @JoinColumn(name = "faturamento_id"))
    @MapKeyEnumerated(EnumType.STRING)
    @MapKeyColumn(name = "canal", length = 20)
    @Column(name = "valor", nullable = false, precision = 12, scale = 2)
    private Map<CanalVenda, BigDecimal> canais = new EnumMap<>(CanalVenda.class);

    @Column(length = 500)
    private String observacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lancado_por_id", nullable = false)
    private Usuario lancadoPor;

    @Column(name = "lancado_em", nullable = false)
    private LocalDateTime lancadoEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "atualizado_por_id")
    private Usuario atualizadoPor;

    @Column(name = "atualizado_em")
    private LocalDateTime atualizadoEm;

    public BigDecimal total() {
        return canais.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal valor(CanalVenda canal) {
        return canais.getOrDefault(canal, BigDecimal.ZERO);
    }
}
