package br.com.harogestao.dto.auth;

import br.com.harogestao.dto.usuario.UsuarioResponse;

import java.time.Instant;

public record LoginResponse(String token, Instant expiraEm, UsuarioResponse usuario) {
}
