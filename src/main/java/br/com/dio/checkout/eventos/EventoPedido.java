package br.com.dio.checkout.eventos;

import br.com.dio.checkout.dominio.Pedido;

import java.time.LocalDateTime;
import java.util.Objects;

public record EventoPedido(TipoEvento tipo, Pedido pedido, LocalDateTime ocorridoEm) {

    public EventoPedido {
        Objects.requireNonNull(tipo);
        Objects.requireNonNull(pedido);
        Objects.requireNonNull(ocorridoEm);
    }

    public static EventoPedido de(TipoEvento tipo, Pedido pedido) {
        return new EventoPedido(tipo, pedido, LocalDateTime.now());
    }
}
