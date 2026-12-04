package br.com.harogestao.controller;

import br.com.harogestao.dto.auth.LoginRequest;
import br.com.harogestao.dto.auth.LoginResponse;
import br.com.harogestao.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        // Atrás do Caddy, o IP real vem do X-Forwarded-For (server.forward-headers-strategy=native).
        return authService.login(request, http.getRemoteAddr());
    }
}
