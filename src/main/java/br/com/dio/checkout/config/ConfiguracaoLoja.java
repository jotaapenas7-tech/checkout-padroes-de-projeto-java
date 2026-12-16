package br.com.dio.checkout.config;

import br.com.dio.checkout.util.Dinheiro;

import java.math.BigDecimal;

/**
 * <h2>Padrão Singleton (criacional)</h2>
 *
 * Guarda as regras gerais da loja (nome, estado de origem dos envios e valor mínimo
 * para frete grátis). Essas regras precisam ser as mesmas em todo o sistema, então
 * existe uma única instância, acessada por {@link #getInstancia()}.
 *
 * <p>Usa o idioma <em>Initialization-on-demand holder</em>: a instância só é criada
 * no primeiro acesso (lazy) e a JVM garante que a criação é thread-safe, sem precisar
 * de {@code synchronized}.</p>
 */
public final class ConfiguracaoLoja {

    private final String nomeLoja;
    private final String ufOrigem;
    private final BigDecimal valorMinimoFreteGratis;

    private ConfiguracaoLoja() {
        this.nomeLoja = "DIO Store";
        this.ufOrigem = "SP";
        this.valorMinimoFreteGratis = Dinheiro.de("199.90");
    }

    private static final class Holder {
        private static final ConfiguracaoLoja INSTANCIA = new ConfiguracaoLoja();
    }

    public static ConfiguracaoLoja getInstancia() {
        return Holder.INSTANCIA;
    }

    public String nomeLoja() {
        return nomeLoja;
    }

    public String ufOrigem() {
        return ufOrigem;
    }

    public BigDecimal valorMinimoFreteGratis() {
        return valorMinimoFreteGratis;
    }
}
