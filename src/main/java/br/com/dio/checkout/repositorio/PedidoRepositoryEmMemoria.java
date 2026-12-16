package br.com.dio.checkout.repositorio;

import br.com.dio.checkout.dominio.Pedido;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class PedidoRepositoryEmMemoria implements PedidoRepository {

    private final Map<String, Pedido> pedidos = new LinkedHashMap<>();

    @Override
    public synchronized void salvar(Pedido pedido) {
        pedidos.put(pedido.numero(), pedido);
    }

    @Override
    public synchronized Optional<Pedido> buscarPorNumero(String numero) {
        return Optional.ofNullable(pedidos.get(numero));
    }

    @Override
    public synchronized List<Pedido> listarTodos() {
        return List.copyOf(pedidos.values());
    }
}
