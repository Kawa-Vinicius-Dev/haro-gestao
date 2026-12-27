package br.com.harogestao.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Valores pagos aos motoboys, editáveis pelo gestor e pelo dono. */
@Entity
@Table(name = "configuracao_pagamento")
@Getter
@Setter
@NoArgsConstructor
public class ConfiguracaoPagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false, unique = true)
    private Empresa empresa;

    @Column(name = "valor_manha", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorManha;

    @Column(name = "valor_tarde", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorTarde;

    @Column(name = "valor_noite", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorNoite;

    @Column(name = "valor_por_entrega", nullable = false, precision = 10, scale = 2)
    private BigDecimal valorPorEntrega;

    @Column(name = "atualizado_em", nullable = false)
    private LocalDateTime atualizadoEm;

    public BigDecimal valorDoTurno(TipoTurno tipo) {
        return switch (tipo) {
            case MANHA -> valorManha;
            case TARDE -> valorTarde;
            case NOITE -> valorNoite;
        };
    }
}
