package br.com.harogestao.service.export;

public record ArquivoExportado(String nome, FormatoExportacao formato, byte[] conteudo) {
}
