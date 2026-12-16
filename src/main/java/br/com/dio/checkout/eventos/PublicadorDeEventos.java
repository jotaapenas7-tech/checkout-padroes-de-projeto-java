package br.com.dio.checkout.eventos;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * <h2>Padrão Observer (comportamental)</h2>
 *
 * Quando um pedido é confirmado, várias coisas precisam acontecer: mandar e-mail, dar baixa
 * no estoque, registrar auditoria... Se o checkout chamasse cada uma diretamente, ele ficaria
 * acoplado a todas e cresceria a cada nova necessidade.
 *
 * <p>Com o Observer, o checkout apenas <em>publica</em> o evento. Os interessados se
 * inscrevem aqui e são avisados automaticamente. Para adicionar, por exemplo, um aviso por
 * WhatsApp, basta criar um novo {@link PedidoObserver} e inscrevê-lo, sem tocar no checkout.</p>
 */
public class PublicadorDeEventos {

    private final List<PedidoObserver> observadores = new CopyOnWriteArrayList<>();

    public void inscrever(PedidoObserver observador) {
        observadores.add(Objects.requireNonNull(observador));
    }

    public void cancelarInscricao(PedidoObserver observador) {
        observadores.remove(observador);
    }

    public void publicar(EventoPedido evento) {
        for (PedidoObserver observador : observadores) {
            observador.notificar(evento);
        }
    }

    public int totalDeObservadores() {
        return observadores.size();
    }
}
