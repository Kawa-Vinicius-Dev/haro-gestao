package br.com.harogestao.controller;

import br.com.harogestao.dto.comum.DecisaoRequest;
import br.com.harogestao.dto.vale.ValeRequest;
import br.com.harogestao.dto.vale.ValeResponse;
import br.com.harogestao.service.ValeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/vales")
@RequiredArgsConstructor
public class ValeController {

    private final ValeService valeService;

    /** Escrita em vales é só do gestor: o dono herda ROLE_GESTOR pela hierarquia, por isso a exclusão explícita. */
    private static final String SO_GESTOR = "hasRole('GESTOR') and !hasRole('DONO')";

    @PostMapping
    @PreAuthorize("hasRole('MOTOBOY') or (hasRole('GESTOR') and !hasRole('DONO'))")
    public ResponseEntity<ValeResponse> criar(@Valid @RequestBody ValeRequest request) {
        ValeResponse criado = valeService.criar(request);
        return Created.em(criado.id(), criado);
    }

    @PutMapping("/{id}")
    @PreAuthorize(SO_GESTOR)
    public ValeResponse atualizar(@PathVariable Long id, @Valid @RequestBody ValeRequest request) {
        return valeService.atualizar(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(SO_GESTOR)
    public ValeResponse decidir(@PathVariable Long id, @Valid @RequestBody DecisaoRequest request) {
        return request.aprovado() ? valeService.aprovar(id) : valeService.rejeitar(id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(SO_GESTOR)
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        valeService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @PreAuthorize("hasRole('GESTOR')")
    public List<ValeResponse> listar(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return valeService.listarPorPeriodo(inicio, fim);
    }

    @GetMapping("/pendentes")
    @PreAuthorize("hasRole('GESTOR')")
    public List<ValeResponse> pendentes() {
        return valeService.listarPendentes();
    }
}
