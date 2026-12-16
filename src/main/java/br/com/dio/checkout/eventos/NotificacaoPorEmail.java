package br.com.dio.checkout.eventos;

import br.com.dio.checkout.config.ConfiguracaoLoja;
import br.com.dio.checkout.dominio.Pedido;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/** Observer que "envia" um e-mail ao cliente (aqui, simulado com uma mensagem no console). */
public class NotificacaoPorEmail implements PedidoObserver {

    private final Consumer<String> saida;
    private final List<String> enviados = new ArrayList<>();

    public NotificacaoPorEmail() {
        this(System.out::println);
    }

    public NotificacaoPorEmail(Consumer<String> saida) {
        this.saida = Objects.requireNonNull(saida);
    }

    @Override
    public void notificar(EventoPedido evento) {
        Pedido pedido = evento.pedido();
        String loja = ConfiguracaoLoja.getInstancia().nomeLoja();
        String texto = switch (evento.tipo()) {
            case PEDIDO_CONFIRMADO -> "Oi, %s! Seu pedido %s na %s foi confirmado e já está sendo separado."
                    .formatted(pedido.cliente().primeiroNome(), pedido.numero(), loja);
            case PAGAMENTO_RECUSADO -> "Oi, %s. O pagamento do pedido %s não foi aprovado. Tente outra forma de pagamento."
                    .formatted(pedido.cliente().primeiroNome(), pedido.numero());
        };
        String email = "[E-MAIL para " + pedido.cliente().email() + "] " + texto;
        enviados.add(email);
        saida.accept(email);
    }

    public List<String> enviados() {
        return Collections.unmodifiableList(enviados);
    }
}
