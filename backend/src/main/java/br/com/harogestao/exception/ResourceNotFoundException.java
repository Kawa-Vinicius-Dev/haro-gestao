package br.com.harogestao.exception;

public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String recurso, Object id) {
        super(recurso + " não encontrado(a): " + id);
    }
}
