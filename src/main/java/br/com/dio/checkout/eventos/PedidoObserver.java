package br.com.dio.checkout.eventos;

/**
 * Observador de eventos de pedido (o "observer" do padrão Observer).
 * Qualquer classe que precise reagir a um pedido confirmado ou recusado implementa esta interface.
 */
@FunctionalInterface
public interface PedidoObserver {

    void notificar(EventoPedido evento);
}
