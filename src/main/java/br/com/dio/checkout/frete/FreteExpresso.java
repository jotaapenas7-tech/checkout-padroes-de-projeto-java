package br.com.dio.checkout.frete;

import br.com.dio.checkout.dominio.TipoEnvio;
import br.com.dio.checkout.util.Dinheiro;

import java.math.BigDecimal;

/** Estratégia de frete rápida. Nunca é grátis. */
public class FreteExpresso extends FreteCalculadoPorPeso {

    @Override
    public TipoEnvio tipo() {
        return TipoEnvio.EXPRESSO;
    }

    @Override
    protected BigDecimal taxaBase() {
        return Dinheiro.de("25.00");
    }

    @Override
    protected BigDecimal valorPorKg() {
        return Dinheiro.de("4.00");
    }

    @Override
    protected BigDecimal adicionalOutroEstado() {
        return Dinheiro.de("15.00");
    }

    @Override
    protected int prazoDiasUteis(boolean outroEstado) {
        return outroEstado ? 3 : 1;
    }

    @Override
    protected boolean ofereceFreteGratis() {
        return false;
    }
}
