package br.com.harogestao.controller;

import br.com.harogestao.domain.TipoLancamento;
import br.com.harogestao.dto.financeiro.DashboardFinanceiroResponse;
import br.com.harogestao.dto.financeiro.LancamentoRequest;
import br.com.harogestao.dto.financeiro.LancamentoResponse;
import br.com.harogestao.dto.financeiro.ResumoGestorResponse;
import br.com.harogestao.service.FinanceiroService;
import br.com.harogestao.service.export.ExportacaoService;
import br.com.harogestao.service.export.FormatoExportacao;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/financeiro")
@RequiredArgsConstructor
public class FinanceiroController {

    private final FinanceiroService financeiroService;
    private final ExportacaoService exportacaoService;

    @GetMapping("/lancamentos")
    @PreAuthorize("hasRole('DONO')")
    public Page<LancamentoResponse> listar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @PageableDefault(size = 50, sort = "data", direction = Sort.Direction.DESC) Pageable pageable) {
        return financeiroService.listar(inicio, fim, pageable);
    }

    @GetMapping("/categorias")
    @PreAuthorize("hasRole('DONO')")
    public List<String> categorias(@RequestParam TipoLancamento tipo) {
        return financeiroService.categorias(tipo);
    }

    @PostMapping("/lancamentos")
    @PreAuthorize("hasRole('DONO')")
    public ResponseEntity<LancamentoResponse> criar(@Valid @RequestBody LancamentoRequest request) {
        LancamentoResponse criado = financeiroService.criar(request);
        return Created.em(criado.id(), criado);
    }

    @PutMapping("/lancamentos/{id}")
    @PreAuthorize("hasRole('DONO')")
    public LancamentoResponse atualizar(@PathVariable Long id, @Valid @RequestBody LancamentoRequest request) {
        return financeiroService.atualizar(id, request);
    }

    @DeleteMapping("/lancamentos/{id}")
    @PreAuthorize("hasRole('DONO')")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        financeiroService.excluir(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('DONO')")
    public DashboardFinanceiroResponse dashboard(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return financeiroService.dashboard(inicio, fim);
    }

    @GetMapping("/exportacao")
    @PreAuthorize("hasRole('DONO')")
    public ResponseEntity<byte[]> exportar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(defaultValue = "XLSX") FormatoExportacao formato) {
        return Downloads.de(exportacaoService.financeiro(inicio, fim, formato));
    }

    /** Cálculos rápidos da tela inicial do gestor. */
    @GetMapping("/resumo-gestor")
    @PreAuthorize("hasRole('GESTOR')")
    public ResumoGestorResponse resumoGestor() {
        return financeiroService.resumoGestor();
    }
}
