package br.com.dio.checkout.pagamento;

import br.com.dio.checkout.dominio.Cliente;

import java.math.BigDecimal;

/**
 * Interface de pagamento que o nosso sistema entende (o "alvo" do padrão Adapter).
 * Ela fala a língua do domínio: valores em reais ({@link BigDecimal}) e enums próprios.
 */
public interface GatewayPagamento {

    ResultadoPagamento cobrar(Cliente cliente, BigDecimal valor, MetodoPagamento metodo);
}
