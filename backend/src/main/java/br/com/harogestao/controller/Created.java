package br.com.harogestao.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

final class Created {

    private Created() {
    }

    /** 201 com header Location apontando para {@code /{id}} abaixo do path atual. */
    static <T> ResponseEntity<T> em(Long id, T body) {
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(id).toUri();
        return ResponseEntity.created(location).body(body);
    }
}
