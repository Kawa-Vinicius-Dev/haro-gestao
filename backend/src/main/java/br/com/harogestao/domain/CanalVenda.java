package br.com.harogestao.domain;

/**
 * Canais de venda, como aparecem no cupom de fechamento de caixa. Para incluir um canal basta um
 * novo valor aqui: o banco guarda o nome. Canais de plataforma recebem repasse, e a diferença entre
 * o bruto e o repasse é a taxa da plataforma.
 */
public enum CanalVenda {
    IFOOD("iFood", true),
    FOOD_99("99 Food", true),
    TELEFONE("Telefone e balcão", false);

    private final String rotulo;
    private final boolean plataforma;

    CanalVenda(String rotulo, boolean plataforma) {
        this.rotulo = rotulo;
        this.plataforma = plataforma;
    }

    public String rotulo() {
        return rotulo;
    }

    /** Recebe repasse com desconto de taxa (iFood, 99 Food). */
    public boolean plataforma() {
        return plataforma;
    }
}
