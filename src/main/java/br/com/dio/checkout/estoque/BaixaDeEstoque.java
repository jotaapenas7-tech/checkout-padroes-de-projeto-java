package br.com.dio.checkout.estoque;

import br.com.dio.checkout.dominio.ItemPedido;
import br.com.dio.checkout.eventos.EventoPedido;
import br.com.dio.checkout.eventos.PedidoObserver;
import br.com.dio.checkout.eventos.TipoEvento;

import java.util.Objects;

/** Observer que retira do estoque os itens de um pedido assim que ele é confirmado. */
public class BaixaDeEstoque implements PedidoObserver {

    private final Estoque estoque;

    public BaixaDeEstoque(Estoque estoque) {
        this.estoque = Objects.requireNonNull(estoque);
    }

    @Override
    public void notificar(EventoPedido evento) {
        if (evento.tipo() != TipoEvento.PEDIDO_CONFIRMADO) {
            return;
        }
        for (ItemPedido item : evento.pedido().itens()) {
            estoque.baixar(item.produto().sku(), item.quantidade());
        }
    }
}
