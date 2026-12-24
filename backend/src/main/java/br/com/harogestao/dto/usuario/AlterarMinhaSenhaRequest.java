package br.com.harogestao.dto.usuario;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Troca da própria senha: exige a senha atual. */
public record AlterarMinhaSenhaRequest(
        @NotBlank String senhaAtual,
        @NotBlank @Size(min = 6, max = 72) String novaSenha) {
}
