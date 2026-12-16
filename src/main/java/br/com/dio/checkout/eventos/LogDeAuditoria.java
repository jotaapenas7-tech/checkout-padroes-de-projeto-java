package br.com.dio.checkout.eventos;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Observer que registra todos os eventos de pedido para auditoria. */
public class LogDeAuditoria implements PedidoObserver {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final List<String> registros = new ArrayList<>();

    @Override
    public void notificar(EventoPedido evento) {
        registros.add("%s %s %s (%s)".formatted(
                evento.ocorridoEm().format(HORA),
                evento.tipo(),
                evento.pedido().numero(),
                evento.pedido().status()));
    }

    public List<String> registros() {
        return Collections.unmodifiableList(registros);
    }
}
