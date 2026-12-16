package br.com.dio.checkout.frete;

import br.com.dio.checkout.dominio.Pedido;
import br.com.dio.checkout.dominio.TipoEnvio;

/**
 * <h2>Padrão Strategy (comportamental)</h2>
 *
 * Cada forma de envio calcula o frete de um jeito diferente. Em vez de um único método
 * cheio de {@code if/else} por tipo de envio, cada regra fica na sua própria classe que
 * implementa esta interface. Quem usa (o {@code CheckoutFacade}) só conhece a interface e
 * escolhe a estratégia em tempo de execução, a partir do {@link TipoEnvio} do pedido.
 *
 * <p>Para criar um novo tipo de frete basta escrever uma nova implementação; o código
 * que já existe não precisa ser alterado (princípio aberto/fechado).</p>
 */
public interface CalculadoraFrete {

    /** Tipo de envio atendido por esta estratégia. */
    TipoEnvio tipo();

    CotacaoFrete cotar(Pedido pedido);
}
