package br.com.harogestao.controller;

import br.com.harogestao.dto.comum.DecisaoRequest;
import br.com.harogestao.dto.jornada.AtualizarJornadaRequest;
import br.com.harogestao.dto.jornada.JornadaResponse;
import br.com.harogestao.dto.jornada.RegistrarJornadaRequest;
import br.com.harogestao.service.JornadaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Dias trabalhados pelos motoboys (turnos e entregas). */
@RestController
@RequestMapping("/api/jornadas")
@RequiredArgsConstructor
public class JornadaController {

    private final JornadaService jornadaService;

    @PostMapping
    @PreAuthorize("hasAnyRole('MOTOBOY','GESTOR')")
    public ResponseEntity<JornadaResponse> registrar(@Valid @RequestBody RegistrarJornadaRequest request) {
        JornadaResponse criada = jornadaService.registrar(request);
        return Created.em(criada.id(), criada);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('MOTOBOY','GESTOR')")
    public JornadaResponse atualizar(@PathVariable Long id, @Valid @RequestBody AtualizarJornadaRequest request) {
        return jornadaService.atualizar(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('GESTOR')")
    public JornadaResponse decidir(@PathVariable Long id, @Valid @RequestBody DecisaoRequest request) {
        return request.aprovado() ? jornadaService.aprovar(id) : jornadaService.rejeitar(id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('GESTOR')")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        jornadaService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @PreAuthorize("hasRole('GESTOR')")
    public List<JornadaResponse> listar(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return jornadaService.listarPorPeriodo(inicio, fim);
    }

    @GetMapping("/pendentes")
    @PreAuthorize("hasRole('GESTOR')")
    public List<JornadaResponse> pendentes() {
        return jornadaService.listarPendentes();
    }
}
