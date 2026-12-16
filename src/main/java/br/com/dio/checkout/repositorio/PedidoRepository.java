package br.com.dio.checkout.repositorio;

import br.com.dio.checkout.dominio.Pedido;

import java.util.List;
import java.util.Optional;

/**
 * Abstrai onde os pedidos são guardados (padrão Repository). Hoje é em memória;
 * amanhã pode ser um banco de dados sem mudar quem usa esta interface.
 */
public interface PedidoRepository {

    void salvar(Pedido pedido);

    Optional<Pedido> buscarPorNumero(String numero);

    List<Pedido> listarTodos();
}
