package br.com.harogestao.service.export;

import java.util.List;

/** Modelo neutro de relatório tabular, renderizado em Excel ou PDF. */
public record Tabela(String titulo, String subtitulo, List<String> cabecalho, List<List<Object>> linhas,
                     List<List<Object>> totais) {
}
