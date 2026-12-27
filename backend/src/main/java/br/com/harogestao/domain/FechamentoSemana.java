package br.com.harogestao.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Semana de pagamento fechada: enquanto existir, turnos e vales dela não podem ser alterados. */
@Entity
@Table(name = "fechamento_semana")
@Getter
@Setter
@NoArgsConstructor
public class FechamentoSemana {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    /** Quinta-feira que abre a semana. */
    @Column(nullable = false)
    private LocalDate inicio;

    @Column(name = "fechada_em", nullable = false)
    private LocalDateTime fechadaEm;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fechada_por_id", nullable = false)
    private Usuario fechadaPor;
}
