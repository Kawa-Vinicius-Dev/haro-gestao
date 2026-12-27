package br.com.harogestao.controller;

import br.com.harogestao.dto.empresa.AtualizarEmpresaRequest;
import br.com.harogestao.dto.empresa.CriarEmpresaRequest;
import br.com.harogestao.dto.empresa.EmpresaResponse;
import br.com.harogestao.service.EmpresaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Área do super admin: cadastro das empresas clientes. */
@RestController
@RequestMapping("/api/admin/empresas")
@PreAuthorize("hasRole('SUPER_ADMIN')")
@RequiredArgsConstructor
public class EmpresaController {

    private final EmpresaService empresaService;

    @GetMapping
    public List<EmpresaResponse> listar() {
        return empresaService.listar();
    }

    @PostMapping
    public ResponseEntity<EmpresaResponse> criar(@Valid @RequestBody CriarEmpresaRequest request) {
        EmpresaResponse criada = empresaService.criar(request);
        return Created.em(criada.id(), criada);
    }

    @PutMapping("/{id}")
    public EmpresaResponse atualizar(@PathVariable Long id, @Valid @RequestBody AtualizarEmpresaRequest request) {
        return empresaService.atualizar(id, request);
    }
}
