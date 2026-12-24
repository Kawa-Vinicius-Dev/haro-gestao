package br.com.harogestao.controller;

import br.com.harogestao.dto.faturamento.FaturamentoPeriodoResponse;
import br.com.harogestao.dto.faturamento.FaturamentoRequest;
import br.com.harogestao.dto.faturamento.FaturamentoResponse;
import br.com.harogestao.dto.faturamento.RepasseRequest;
import br.com.harogestao.dto.faturamento.RepasseResponse;
import br.com.harogestao.service.FaturamentoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Faturamento diário e repasses das plataformas: gerente lança, dono vê e corrige fora do prazo. */
@RestController
@RequestMapping("/api/faturamento")
@RequiredArgsConstructor
@PreAuthorize("hasRole('GESTOR')")
public class FaturamentoController {

    private final FaturamentoService faturamentoService;

    @GetMapping
    public FaturamentoPeriodoResponse listar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return faturamentoService.listar(inicio, fim);
    }

    @PostMapping
    public ResponseEntity<FaturamentoResponse> lancar(@Valid @RequestBody FaturamentoRequest request) {
        FaturamentoResponse criado = faturamentoService.lancar(request);
        return Created.em(criado.id(), criado);
    }

    @PutMapping("/{id}")
    public FaturamentoResponse atualizar(@PathVariable Long id, @Valid @RequestBody FaturamentoRequest request) {
        return faturamentoService.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        faturamentoService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/repasses")
    public List<RepasseResponse> listarRepasses(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return faturamentoService.listarRepasses(inicio, fim);
    }

    @PostMapping("/repasses")
    public ResponseEntity<RepasseResponse> lancarRepasse(@Valid @RequestBody RepasseRequest request) {
        RepasseResponse criado = faturamentoService.lancarRepasse(request);
        return Created.em(criado.id(), criado);
    }

    @PutMapping("/repasses/{id}")
    public RepasseResponse atualizarRepasse(@PathVariable Long id, @Valid @RequestBody RepasseRequest request) {
        return faturamentoService.atualizarRepasse(id, request);
    }

    @DeleteMapping("/repasses/{id}")
    public ResponseEntity<Void> excluirRepasse(@PathVariable Long id) {
        faturamentoService.excluirRepasse(id);
        return ResponseEntity.noContent().build();
    }
}
