package br.com.harogestao.dto.usuario;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AtualizarUsuarioRequest(
        @NotBlank @Size(max = 120) String nome,
        @Pattern(regexp = Telefone.REGEX, message = "telefone inválido") String telefone,
        @NotNull Boolean ativo) {
}
