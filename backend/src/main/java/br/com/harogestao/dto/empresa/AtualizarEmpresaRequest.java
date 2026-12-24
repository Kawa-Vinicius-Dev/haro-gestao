package br.com.harogestao.dto.empresa;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AtualizarEmpresaRequest(@NotBlank @Size(max = 120) String nome, @NotNull Boolean ativa) {
}
