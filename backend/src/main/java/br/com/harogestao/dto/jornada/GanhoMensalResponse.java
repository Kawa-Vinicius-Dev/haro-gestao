package br.com.harogestao.dto.jornada;

import java.math.BigDecimal;
import java.util.List;

public record GanhoMensalResponse(int ano, int mes, int diasTrabalhados, int entregas,
                                  BigDecimal valorTurnos, BigDecimal valorEntregas, BigDecimal total,
                                  List<JornadaResponse> jornadas) {
}
