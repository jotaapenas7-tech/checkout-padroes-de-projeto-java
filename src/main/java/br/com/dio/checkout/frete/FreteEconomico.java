package br.com.dio.checkout.frete;

import br.com.dio.checkout.dominio.TipoEnvio;
import br.com.dio.checkout.util.Dinheiro;

import java.math.BigDecimal;

/** Estratégia de frete mais barata e mais lenta. Tem frete grátis acima do valor mínimo da loja. */
public class FreteEconomico extends FreteCalculadoPorPeso {

    @Override
    public TipoEnvio tipo() {
        return TipoEnvio.ECONOMICO;
    }

    @Override
    protected BigDecimal taxaBase() {
        return Dinheiro.de("15.00");
    }

    @Override
    protected BigDecimal valorPorKg() {
        return Dinheiro.de("2.00");
    }

    @Override
    protected BigDecimal adicionalOutroEstado() {
        return Dinheiro.de("10.00");
    }

    @Override
    protected int prazoDiasUteis(boolean outroEstado) {
        return outroEstado ? 8 : 5;
    }
}
