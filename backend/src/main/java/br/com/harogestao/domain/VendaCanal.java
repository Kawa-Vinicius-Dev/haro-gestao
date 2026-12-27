package br.com.harogestao.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Valor bruto e, se informado, número de pedidos de um canal no dia. */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VendaCanal {

    @Column(name = "valor", nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(name = "pedidos")
    private Integer pedidos;
}
