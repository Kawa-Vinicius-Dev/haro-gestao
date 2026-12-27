package br.com.harogestao.controller;

import br.com.harogestao.dto.jornada.GanhoMensalResponse;
import br.com.harogestao.dto.jornada.PainelMotoboyResponse;
import br.com.harogestao.dto.vale.ValeResponse;
import br.com.harogestao.service.JornadaService;
import br.com.harogestao.service.ValeService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/** Dados do próprio motoboy logado. */
@RestController
@RequestMapping("/api/motoboy")
@PreAuthorize("hasRole('MOTOBOY')")
@RequiredArgsConstructor
public class MotoboyController {

    private final JornadaService jornadaService;
    private final ValeService valeService;

    @GetMapping("/painel")
    public PainelMotoboyResponse painel() {
        return jornadaService.painelDoMotoboy();
    }

    /** @param mes no formato AAAA-MM, ex.: 2027-01 */
    @GetMapping("/ganhos")
    public GanhoMensalResponse ganhos(@RequestParam YearMonth mes) {
        return jornadaService.ganhoMensal(mes);
    }

    @GetMapping("/vales")
    public List<ValeResponse> vales(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return valeService.meusVales(inicio, fim);
    }
}
