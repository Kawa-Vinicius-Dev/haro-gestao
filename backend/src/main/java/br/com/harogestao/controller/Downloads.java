package br.com.harogestao.controller;

import br.com.harogestao.service.export.ArquivoExportado;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

final class Downloads {

    private Downloads() {
    }

    static ResponseEntity<byte[]> de(ArquivoExportado arquivo) {
        return ResponseEntity.ok()
                .contentType(arquivo.formato().mediaType())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(arquivo.nome()).build().toString())
                .body(arquivo.conteudo());
    }
}
