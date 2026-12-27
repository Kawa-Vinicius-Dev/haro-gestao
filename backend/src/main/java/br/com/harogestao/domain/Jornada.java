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

/**
 * Dia de trabalho de um motoboy: turnos trabalhados e entregas feitas.
 * Os valores dos turnos e da entrega são copiados da configuração no momento
 * do registro, para que reajustes futuros não alterem pagamentos passados.
 */
@Entity
@Table(name = "jornada")
@Getter
@Setter
@NoArgsConstructor
public class Jornada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "motoboy_id", nullable = false)
    private Usuario motoboy;

    @Column(nullable = false)
    private LocalDate data;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "jornada_turno", joinColumns = @JoinColumn(name = "jornada_id"))
    @MapKeyEnumerated(EnumType.STRING)
    @MapKeyColumn(name = "tipo", length = 10)
    @Column(name = "valor", nullable = false, precision = 10, scale = 2)
    private Map<TipoTurno, BigDecimal> turnos = new EnumMap<>(TipoTurno.class);

    @Column(name = "quantidade_entregas", nullable = false)
    private int quantidadeEntregas;

    @Column(name = "valor_por_entrega", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorPorEntrega;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusAprovacao status = StatusAprovacao.PENDENTE;

    @Column(length = 500)
    private String observacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registrado_por_id", nullable = false)
    private Usuario registradoPor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aprovado_por_id")
    private Usuario aprovadoPor;

    @Column(name = "aprovado_em")
    private LocalDateTime aprovadoEm;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    public BigDecimal valorTurnos() {
        return turnos.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal valorEntregas() {
        return valorPorEntrega.multiply(BigDecimal.valueOf(quantidadeEntregas));
    }

    public BigDecimal valorTotal() {
        return valorTurnos().add(valorEntregas());
    }
}
