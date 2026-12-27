package br.com.harogestao.dto.usuario;

/** Normaliza telefone para só dígitos (DDD + número); vazio vira nulo. */
public final class Telefone {

    /** 10 dígitos (fixo) ou 11 (celular), com DDD. */
    public static final String REGEX = "^$|^\\(?\\d{2}\\)?\\s?9?\\d{4}-?\\d{4}$";

    private Telefone() {
    }

    public static String normalizar(String telefone) {
        if (telefone == null) {
            return null;
        }
        String digitos = telefone.replaceAll("\\D", "");
        return digitos.isEmpty() ? null : digitos;
    }
}
