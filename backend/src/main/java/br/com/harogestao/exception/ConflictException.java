package br.com.harogestao.exception;

/** Registro duplicado ou em conflito com o estado atual (HTTP 409). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
