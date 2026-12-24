package br.com.harogestao.domain;

/**
 * Canais em que o faturamento do dia é separado. Para incluir um canal (ex.: balcão e delivery
 * próprio separados), basta um novo valor aqui: o banco guarda o nome do canal.
 */
public enum CanalVenda {
    IFOOD("iFood"),
    OUTROS("Balcão e delivery próprio");

    private final String rotulo;

    CanalVenda(String rotulo) {
        this.rotulo = rotulo;
    }

    public String rotulo() {
        return rotulo;
    }
}
