package br.com.harogestao.dto.usuario;

import br.com.harogestao.domain.Papel;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CriarUsuarioRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Email @Size(max = 160) String email,
        @Pattern(regexp = Telefone.REGEX, message = "telefone inválido") String telefone,
        @NotBlank @Size(min = 6, max = 72) String senha,
        @NotNull Papel papel) {
}
