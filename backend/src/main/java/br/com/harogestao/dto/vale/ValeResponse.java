package br.com.harogestao.dto.vale;

import br.com.harogestao.domain.StatusAprovacao;
import br.com.harogestao.domain.Vale;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ValeResponse(Long id, Long motoboyId, String motoboyNome, LocalDate data, BigDecimal valor,
                           String observacao, StatusAprovacao status) {

    public static ValeResponse from(Vale v) {
        return new ValeResponse(v.getId(), v.getMotoboy().getId(), v.getMotoboy().getNome(), v.getData(),
                v.getValor(), v.getObservacao(), v.getStatus());
    }
}
