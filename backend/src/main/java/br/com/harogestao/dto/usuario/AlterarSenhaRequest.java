package br.com.harogestao.dto.usuario;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Troca da senha de um usuário gerenciado (por dono ou gestor). */
public record AlterarSenhaRequest(@NotBlank @Size(min = 6, max = 72) String novaSenha) {
}
