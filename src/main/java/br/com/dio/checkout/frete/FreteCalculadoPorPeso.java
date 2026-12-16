package br.com.dio.checkout.frete;

import br.com.dio.checkout.config.ConfiguracaoLoja;
import br.com.dio.checkout.dominio.Endereco;
import br.com.dio.checkout.dominio.Pedido;
import br.com.dio.checkout.util.Dinheiro;

import java.math.BigDecimal;

/**
 * <h2>Padrão Template Method (comportamental)</h2>
 *
 * Os fretes Econômico e Expresso seguem o mesmo roteiro: descobrir se o destino é em
 * outro estado, checar se o pedido ganha frete grátis e somar taxa base + valor por kg
 * + adicional interestadual. Só os números e o prazo mudam.
 *
 * <p>O roteiro fica no método {@code final} {@link #cotar(Pedido)} (o "template") e as
 * subclasses preenchem apenas os passos que variam. Isso evita copiar e colar a mesma
 * lógica em cada estratégia de frete.</p>
 */
public abstract class FreteCalculadoPorPeso implements CalculadoraFrete {

    private final ConfiguracaoLoja configuracao = ConfiguracaoLoja.getInstancia();

    @Override
    public final CotacaoFrete cotar(Pedido pedido) {
        Endereco destino = pedido.enderecoEntrega().orElseThrow(() ->
                new IllegalArgumentException("O envio " + tipo().descricao() + " precisa de endereço de entrega"));

        boolean outroEstado = !configuracao.ufOrigem().equals(destino.uf());
        int prazo = prazoDiasUteis(outroEstado);

        if (ofereceFreteGratis() && pedido.subtotal().compareTo(configuracao.valorMinimoFreteGratis()) >= 0) {
            return new CotacaoFrete(tipo(), Dinheiro.ZERO, prazo);
        }

        BigDecimal valor = taxaBase().add(valorPorKg().multiply(pedido.pesoTotalKg()));
        if (outroEstado) {
            valor = valor.add(adicionalOutroEstado());
        }
        return new CotacaoFrete(tipo(), valor, prazo);
    }

    protected abstract BigDecimal taxaBase();

    protected abstract BigDecimal valorPorKg();

    protected abstract BigDecimal adicionalOutroEstado();

    protected abstract int prazoDiasUteis(boolean outroEstado);

    /** Gancho (hook) opcional: por padrão o frete grátis vale para todos. */
    protected boolean ofereceFreteGratis() {
        return true;
    }
}
