package br.com.dio.checkout.pagamento;

public class PagamentoRecusadoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String numeroPedido;

    public PagamentoRecusadoException(String numeroPedido, String motivo) {
        super("Pagamento do pedido " + numeroPedido + " recusado: " + motivo);
        this.numeroPedido = numeroPedido;
    }

    public String numeroPedido() {
        return numeroPedido;
    }
}
