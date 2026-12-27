package br.com.harogestao.dto.empresa;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cria a empresa cliente já com o usuário dono. */
public record CriarEmpresaRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Size(max = 120) String donoNome,
        @NotBlank @Email @Size(max = 160) String donoEmail,
        @NotBlank @Size(min = 6, max = 72) String donoSenha) {
}
