package br.com.harogestao.dto.faturamento;

import br.com.harogestao.domain.CanalVenda;
import br.com.harogestao.domain.FaturamentoDia;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.TreeMap;

/** {@code editavel} diz se quem consulta ainda pode corrigir este dia. */
public record FaturamentoResponse(
        Long id,
        LocalDate data,
        Map<CanalVenda, VendaCanalDto> canais,
        BigDecimal total,
        Integer pedidos,
        String observacao,
        String lancadoPor,
        LocalDateTime lancadoEm,
        String atualizadoPor,
        LocalDateTime atualizadoEm,
        boolean editavel) {

    public static FaturamentoResponse from(FaturamentoDia f, boolean editavel) {
        Map<CanalVenda, VendaCanalDto> canais = new TreeMap<>();
        f.getCanais().forEach((canal, venda) -> canais.put(canal, VendaCanalDto.from(venda)));
        return new FaturamentoResponse(f.getId(), f.getData(), canais, f.total(), f.pedidos(), f.getObservacao(),
                f.getLancadoPor().getNome(), f.getLancadoEm(),
                f.getAtualizadoPor() == null ? null : f.getAtualizadoPor().getNome(), f.getAtualizadoEm(), editavel);
    }
}
