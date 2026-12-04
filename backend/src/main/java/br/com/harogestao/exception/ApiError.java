package br.com.harogestao.exception;

import java.time.Instant;
import java.util.List;

public record ApiError(Instant timestamp, int status, String message, String path, List<String> errors) {

    public static ApiError of(int status, String message, String path) {
        return new ApiError(Instant.now(), status, message, path, List.of());
    }

    public static ApiError of(int status, String message, String path, List<String> errors) {
        return new ApiError(Instant.now(), status, message, path, errors);
    }
}
