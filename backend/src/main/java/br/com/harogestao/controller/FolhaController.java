package br.com.harogestao.controller;

import br.com.harogestao.dto.folha.FolhaSemanalResponse;
import br.com.harogestao.service.FechamentoSemanaService;
import br.com.harogestao.service.FolhaService;
import br.com.harogestao.service.export.ExportacaoService;
import br.com.harogestao.service.export.FormatoExportacao;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** Folha semanal dos motoboys. {@code data} é qualquer dia da semana desejada (padrão: hoje). */
@RestController
@RequestMapping("/api/folhas/semanal")
@PreAuthorize("hasRole('GESTOR')")
@RequiredArgsConstructor
public class FolhaController {

    private final FolhaService folhaService;
    private final ExportacaoService exportacaoService;
    private final FechamentoSemanaService fechamentoService;

    @GetMapping
    public FolhaSemanalResponse gerar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return folhaService.gerar(data);
    }

    /** Gestor fecha a semana: turnos e vales dela ficam só leitura. */
    @PostMapping("/fechamento")
    @PreAuthorize("hasRole('GESTOR')")
    public ResponseEntity<Void> fechar(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        fechamentoService.fechar(data);
        return ResponseEntity.noContent().build();
    }

    /** Só o dono reabre uma semana fechada. */
    @DeleteMapping("/fechamento")
    @PreAuthorize("hasRole('DONO')")
    public ResponseEntity<Void> reabrir(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        fechamentoService.reabrir(data);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/exportacao")
    public ResponseEntity<byte[]> exportar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
            @RequestParam(defaultValue = "PDF") FormatoExportacao formato) {
        return Downloads.de(exportacaoService.folhaSemanal(data, formato));
    }
}
