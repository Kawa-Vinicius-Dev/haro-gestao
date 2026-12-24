package br.com.harogestao.controller;

import br.com.harogestao.domain.TipoContagem;
import br.com.harogestao.dto.estoque.ContagemDetalheResponse;
import br.com.harogestao.dto.estoque.ContagemRequest;
import br.com.harogestao.dto.estoque.ContagemResumoResponse;
import br.com.harogestao.dto.estoque.ItemEstoqueRequest;
import br.com.harogestao.dto.estoque.ItemEstoqueResponse;
import br.com.harogestao.dto.estoque.ListaComprasResponse;
import br.com.harogestao.service.EstoqueService;
import br.com.harogestao.service.export.ExportacaoService;
import br.com.harogestao.service.export.FormatoExportacao;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Estoque: itens, contagens diárias e semanais, lista de compras. Dono herda acesso do gestor. */
@RestController
@RequestMapping("/api/estoque")
@PreAuthorize("hasRole('GESTOR')")
@RequiredArgsConstructor
public class EstoqueController {

    private final EstoqueService estoqueService;
    private final ExportacaoService exportacaoService;

    /** Itens com a quantidade atual. Use {@code diarios=true} para montar a contagem diária. */
    @GetMapping("/itens")
    public List<ItemEstoqueResponse> listarItens(@RequestParam(defaultValue = "false") boolean diarios) {
        return estoqueService.listarItens(diarios);
    }

    @PostMapping("/itens")
    public ResponseEntity<ItemEstoqueResponse> criarItem(@Valid @RequestBody ItemEstoqueRequest request) {
        ItemEstoqueResponse criado = estoqueService.criarItem(request);
        return Created.em(criado.id(), criado);
    }

    @PutMapping("/itens/{id}")
    public ItemEstoqueResponse atualizarItem(@PathVariable Long id, @Valid @RequestBody ItemEstoqueRequest request) {
        return estoqueService.atualizarItem(id, request);
    }

    @DeleteMapping("/itens/{id}")
    public ResponseEntity<Void> excluirItem(@PathVariable Long id) {
        estoqueService.excluirItem(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/contagens")
    public ResponseEntity<ContagemDetalheResponse> registrarContagem(@Valid @RequestBody ContagemRequest request) {
        ContagemDetalheResponse criada = estoqueService.registrarContagem(request);
        return Created.em(criada.id(), criada);
    }

    @GetMapping("/contagens")
    public List<ContagemResumoResponse> listarContagens(
            @RequestParam(required = false) TipoContagem tipo,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        return estoqueService.listarContagens(tipo, inicio, fim);
    }

    @GetMapping("/contagens/ultima")
    public ContagemDetalheResponse ultimaContagem(@RequestParam TipoContagem tipo) {
        return estoqueService.ultimaContagem(tipo);
    }

    @GetMapping("/contagens/{id}")
    public ContagemDetalheResponse buscarContagem(@PathVariable Long id) {
        return estoqueService.buscarContagem(id);
    }

    @GetMapping("/contagens/{id}/exportacao")
    public ResponseEntity<byte[]> exportarContagem(@PathVariable Long id,
                                                   @RequestParam(defaultValue = "PDF") FormatoExportacao formato) {
        return Downloads.de(exportacaoService.contagem(id, formato));
    }

    @GetMapping("/lista-compras")
    public ListaComprasResponse listaDeCompras() {
        return estoqueService.listaDeCompras();
    }

    @GetMapping("/lista-compras/exportacao")
    public ResponseEntity<byte[]> exportarListaDeCompras(@RequestParam(defaultValue = "PDF") FormatoExportacao formato) {
        return Downloads.de(exportacaoService.listaDeCompras(formato));
    }
}
