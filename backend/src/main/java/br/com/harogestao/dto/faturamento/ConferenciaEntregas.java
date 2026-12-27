package br.com.harogestao.dto.faturamento;

/**
 * Entregas do cupom x entregas lançadas no turno do motoboy no mesmo dia (turno rejeitado não conta).
 * {@code entregasLancadas} nulo: o motoboy não tem turno lançado no dia. {@code diferenca = cupom - lançadas}.
 */
public record ConferenciaEntregas(Long motoboyId, String nome, int entregasCupom, Integer entregasLancadas, int diferenca) {

    public boolean divergente() {
        return diferenca != 0;
    }
}
