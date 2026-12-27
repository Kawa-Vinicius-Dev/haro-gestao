package br.com.harogestao.controller;

import br.com.harogestao.dto.empresa.ConfiguracaoPagamentoDto;
import br.com.harogestao.service.ConfiguracaoPagamentoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/configuracao-pagamento")
@RequiredArgsConstructor
public class ConfiguracaoPagamentoController {

    private final ConfiguracaoPagamentoService service;

    @GetMapping
    @PreAuthorize("hasAnyRole('GESTOR','MOTOBOY')")
    public ConfiguracaoPagamentoDto obter() {
        return service.obter();
    }

    @PutMapping
    @PreAuthorize("hasRole('GESTOR')")
    public ConfiguracaoPagamentoDto atualizar(@Valid @RequestBody ConfiguracaoPagamentoDto dto) {
        return service.atualizar(dto);
    }
}
