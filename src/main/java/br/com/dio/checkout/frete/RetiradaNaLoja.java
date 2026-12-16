package br.com.dio.checkout.frete;

import br.com.dio.checkout.dominio.Pedido;
import br.com.dio.checkout.dominio.TipoEnvio;
import br.com.dio.checkout.util.Dinheiro;

/** Estratégia sem custo: o cliente busca o pedido na loja no dia útil seguinte. */
public class RetiradaNaLoja implements CalculadoraFrete {

    @Override
    public TipoEnvio tipo() {
        return TipoEnvio.RETIRADA_NA_LOJA;
    }

    @Override
    public CotacaoFrete cotar(Pedido pedido) {
        return new CotacaoFrete(tipo(), Dinheiro.ZERO, 1);
    }
}
