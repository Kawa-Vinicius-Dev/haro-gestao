package br.com.harogestao.dto.faturamento;

import br.com.harogestao.domain.CanalVenda;
import br.com.harogestao.domain.FaturamentoDia;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * {@code editavel} diz se quem consulta ainda pode corrigir este dia. {@code conferencia} compara as
 * entregas do cupom com as lançadas nos turnos; {@code divergencias} conta os motoboys que não batem.
 */
public record FaturamentoResponse(
        Long id,
        LocalDate data,
        Map<CanalVenda, VendaCanalDto> canais,
        BigDecimal total,
        Integer pedidos,
        BigDecimal diferencaCaixa,
        List<ConferenciaEntregas> conferencia,
        long divergencias,
        String observacao,
        String lancadoPor,
        LocalDateTime lancadoEm,
        String atualizadoPor,
        LocalDateTime atualizadoEm,
        boolean editavel) {

    public static FaturamentoResponse from(FaturamentoDia f, boolean editavel, List<ConferenciaEntregas> conferencia) {
        Map<CanalVenda, VendaCanalDto> canais = new TreeMap<>();
        f.getCanais().forEach((canal, venda) -> canais.put(canal, VendaCanalDto.from(venda)));
        return new FaturamentoResponse(f.getId(), f.getData(), canais, f.total(), f.pedidos(),
                f.getDiferencaCaixa(), conferencia, conferencia.stream().filter(ConferenciaEntregas::divergente).count(),
                f.getObservacao(),
                f.getLancadoPor().getNome(), f.getLancadoEm(),
                f.getAtualizadoPor() == null ? null : f.getAtualizadoPor().getNome(), f.getAtualizadoEm(), editavel);
    }
}
