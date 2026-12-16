package br.com.dio.checkout.fachada;

import br.com.dio.checkout.frete.CotacaoFrete;
import br.com.dio.checkout.pagamento.MetodoPagamento;
import br.com.dio.checkout.util.Dinheiro;

import java.math.BigDecimal;

/** Resumo de uma compra finalizada com sucesso. */
public record Recibo(
        String numeroPedido,
        BigDecimal subtotal,
        CotacaoFrete frete,
        BigDecimal total,
        MetodoPagamento metodoPagamento,
        String codigoTransacao) {

    public String formatado() {
        String valorFrete = frete.gratis() ? "GRÁTIS" : Dinheiro.formatar(frete.valor());
        return """
                Pedido %s (PAGO)
                  Subtotal ......... %s
                  Frete ............ %s (%s)
                  Total ............ %s
                  Pagamento ........ %s, transação %s"""
                .formatted(numeroPedido,
                        Dinheiro.formatar(subtotal),
                        valorFrete, frete.descricao(),
                        Dinheiro.formatar(total),
                        metodoPagamento.descricao(), codigoTransacao);
    }
}
