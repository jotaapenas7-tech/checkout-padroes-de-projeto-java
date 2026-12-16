package br.com.dio.checkout.estoque;

public class EstoqueInsuficienteException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public EstoqueInsuficienteException(String sku, int pedido, int disponivel) {
        super("Estoque insuficiente para o produto %s: pedido %d, disponível %d".formatted(sku, pedido, disponivel));
    }
}
