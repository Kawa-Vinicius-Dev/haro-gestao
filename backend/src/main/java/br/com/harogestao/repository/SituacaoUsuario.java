package br.com.harogestao.repository;

/** O mínimo necessário para validar uma sessão sem carregar a entidade inteira. */
public record SituacaoUsuario(int tokenVersao, boolean ativo, boolean empresaAtiva) {
}
