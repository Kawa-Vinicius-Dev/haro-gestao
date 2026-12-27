package br.com.harogestao.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nulo apenas para o super admin, que não pertence a nenhuma empresa. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(name = "senha_hash", nullable = false, length = 100)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Papel papel;

    @Column(nullable = false)
    private boolean ativo = true;

    /** Somente dígitos (DDD + número). */
    @Column(length = 20)
    private String telefone;

    /** Incrementada ao trocar a senha ou desativar: invalida tokens já emitidos. */
    @Column(name = "token_versao", nullable = false)
    private int tokenVersao;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;

    public void revogarSessoes() {
        tokenVersao++;
    }
}
