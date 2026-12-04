package br.com.harogestao.service.export;

import org.springframework.http.MediaType;

public enum FormatoExportacao {
    XLSX("xlsx", MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")),
    PDF("pdf", MediaType.APPLICATION_PDF);

    private final String extensao;
    private final MediaType mediaType;

    FormatoExportacao(String extensao, MediaType mediaType) {
        this.extensao = extensao;
        this.mediaType = mediaType;
    }

    public String extensao() {
        return extensao;
    }

    public MediaType mediaType() {
        return mediaType;
    }
}
