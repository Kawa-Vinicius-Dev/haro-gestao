package br.com.harogestao.controller;

import br.com.harogestao.dto.auth.LoginResponse;
import br.com.harogestao.dto.usuario.AlterarMinhaSenhaRequest;
import br.com.harogestao.dto.usuario.AlterarSenhaRequest;
import br.com.harogestao.dto.usuario.AtualizarUsuarioRequest;
import br.com.harogestao.dto.usuario.CriarUsuarioRequest;
import br.com.harogestao.dto.usuario.UsuarioResponse;
import br.com.harogestao.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping("/me")
    public UsuarioResponse eu() {
        return usuarioService.eu();
    }

    @GetMapping
    @PreAuthorize("hasRole('GESTOR')")
    public List<UsuarioResponse> listar() {
        return usuarioService.listar();
    }

    @GetMapping("/motoboys")
    @PreAuthorize("hasRole('GESTOR')")
    public List<UsuarioResponse> listarMotoboys() {
        return usuarioService.listarMotoboysAtivos();
    }

    @PostMapping
    @PreAuthorize("hasRole('GESTOR')")
    public ResponseEntity<UsuarioResponse> criar(@Valid @RequestBody CriarUsuarioRequest request) {
        UsuarioResponse criado = usuarioService.criar(request);
        return Created.em(criado.id(), criado);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('GESTOR')")
    public UsuarioResponse atualizar(@PathVariable Long id, @Valid @RequestBody AtualizarUsuarioRequest request) {
        return usuarioService.atualizar(id, request);
    }

    /** Qualquer usuário troca a própria senha informando a atual; recebe um token novo. */
    @PatchMapping("/me/senha")
    public LoginResponse alterarMinhaSenha(@Valid @RequestBody AlterarMinhaSenhaRequest request) {
        return usuarioService.alterarMinhaSenha(request);
    }

    /** Dono e gestor redefinem a senha de quem gerenciam. */
    @PatchMapping("/{id}/senha")
    @PreAuthorize("hasRole('GESTOR')")
    public ResponseEntity<Void> alterarSenha(@PathVariable Long id, @Valid @RequestBody AlterarSenhaRequest request) {
        usuarioService.alterarSenha(id, request);
        return ResponseEntity.noContent().build();
    }
}
