package br.com.dio.checkout.frete;

import br.com.dio.checkout.dominio.Endereco;
import br.com.dio.checkout.dominio.Pedido;
import br.com.dio.checkout.dominio.Produto;
import br.com.dio.checkout.dominio.TipoEnvio;
import br.com.dio.checkout.util.Dinheiro;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static br.com.dio.checkout.Fixtures.MOUSEPAD;
import static br.com.dio.checkout.Fixtures.TECLADO;
import static br.com.dio.checkout.Fixtures.cliente;
import static br.com.dio.checkout.Fixtures.enderecoEmSaoPaulo;
import static br.com.dio.checkout.Fixtures.enderecoNaBahia;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalculadoraFreteTest {

    private final CalculadoraFrete economico = new FreteEconomico();
    private final CalculadoraFrete expresso = new FreteExpresso();
    private final CalculadoraFrete retirada = new RetiradaNaLoja();

    @Test
    @DisplayName("Econômico no mesmo estado: taxa base + valor por kg")
    void economicoMesmoEstado() {
        CotacaoFrete cotacao = economico.cotar(pedido(enderecoEmSaoPaulo(), TipoEnvio.ECONOMICO, MOUSEPAD));

        assertEquals(Dinheiro.de("15.80"), cotacao.valor()); // 15,00 + 0,40 kg x 2,00
        assertEquals(5, cotacao.prazoDiasUteis());
    }

    @Test
    @DisplayName("Econômico para outro estado cobra adicional e demora mais")
    void economicoOutroEstado() {
        CotacaoFrete cotacao = economico.cotar(pedido(enderecoNaBahia(), TipoEnvio.ECONOMICO, MOUSEPAD));

        assertEquals(Dinheiro.de("25.80"), cotacao.valor()); // 15,00 + 0,80 + 10,00
        assertEquals(8, cotacao.prazoDiasUteis());
    }

    @Test
    @DisplayName("Econômico é grátis a partir do valor mínimo da loja")
    void economicoGratisAPartirDoMinimo() {
        Produto exatamenteNoMinimo = new Produto("KIT", "Kit", Dinheiro.de("199.90"), Dinheiro.de("2.00"));

        CotacaoFrete cotacao = economico.cotar(pedido(enderecoNaBahia(), TipoEnvio.ECONOMICO, exatamenteNoMinimo));

        assertTrue(cotacao.gratis());
        assertEquals(8, cotacao.prazoDiasUteis());
    }

    @Test
    @DisplayName("Expresso nunca é grátis, mesmo acima do valor mínimo")
    void expressoNuncaEGratis() {
        CotacaoFrete cotacao = expresso.cotar(pedido(enderecoNaBahia(), TipoEnvio.EXPRESSO, TECLADO));

        assertFalse(cotacao.gratis());
        assertEquals(Dinheiro.de("44.40"), cotacao.valor()); // 25,00 + 1,10 kg x 4,00 + 15,00
        assertEquals(3, cotacao.prazoDiasUteis());
    }

    @Test
    @DisplayName("Retirada na loja não tem custo")
    void retiradaSemCusto() {
        CotacaoFrete cotacao = retirada.cotar(pedido(null, TipoEnvio.RETIRADA_NA_LOJA, TECLADO));

        assertTrue(cotacao.gratis());
        assertEquals(1, cotacao.prazoDiasUteis());
    }

    @Test
    @DisplayName("Cada estratégia informa o tipo de envio que atende")
    void cadaEstrategiaInformaSeuTipo() {
        assertEquals(TipoEnvio.ECONOMICO, economico.tipo());
        assertEquals(TipoEnvio.EXPRESSO, expresso.tipo());
        assertEquals(TipoEnvio.RETIRADA_NA_LOJA, retirada.tipo());
    }

    private static Pedido pedido(Endereco destino, TipoEnvio tipo, Produto produto) {
        return Pedido.builder().cliente(cliente()).entregarEm(destino).tipoEnvio(tipo).item(produto, 1).build();
    }
}
