package br.com.dio.checkout.dominio;

import br.com.dio.checkout.util.Dinheiro;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static br.com.dio.checkout.Fixtures.MOUSEPAD;
import static br.com.dio.checkout.Fixtures.TECLADO;
import static br.com.dio.checkout.Fixtures.cliente;
import static br.com.dio.checkout.Fixtures.enderecoEmSaoPaulo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PedidoBuilderTest {

    @Test
    @DisplayName("Builder monta um pedido válido passo a passo")
    void montaPedidoValido() {
        Pedido pedido = Pedido.builder()
                .cliente(cliente())
                .entregarEm(enderecoEmSaoPaulo())
                .tipoEnvio(TipoEnvio.EXPRESSO)
                .item(TECLADO, 1)
                .item(MOUSEPAD, 2)
                .build();

        assertTrue(pedido.numero().startsWith("PED-"));
        assertEquals(TipoEnvio.EXPRESSO, pedido.tipoEnvio());
        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, pedido.status());
        assertEquals(2, pedido.itens().size());
        assertEquals(3, pedido.quantidadeDeItens());
        assertEquals(Dinheiro.de("469.70"), pedido.subtotal());
        assertEquals(0, pedido.pesoTotalKg().compareTo(Dinheiro.de("1.90")));
    }

    @Test
    @DisplayName("Builder soma a quantidade quando o mesmo produto é adicionado de novo")
    void somaQuantidadeDoMesmoProduto() {
        Pedido pedido = Pedido.builder()
                .cliente(cliente())
                .entregarEm(enderecoEmSaoPaulo())
                .item(MOUSEPAD, 1)
                .item(MOUSEPAD, 2)
                .build();

        assertEquals(1, pedido.itens().size());
        assertEquals(3, pedido.itens().get(0).quantidade());
    }

    @Test
    @DisplayName("Builder recusa pedido sem itens")
    void recusaPedidoSemItens() {
        Pedido.Builder builder = Pedido.builder().cliente(cliente()).entregarEm(enderecoEmSaoPaulo());

        IllegalStateException erro = assertThrows(IllegalStateException.class, builder::build);
        assertTrue(erro.getMessage().contains("pelo menos um item"));
    }

    @Test
    @DisplayName("Builder exige endereço quando o pedido vai ser entregue")
    void exigeEnderecoParaEntrega() {
        Pedido.Builder builder = Pedido.builder().cliente(cliente()).tipoEnvio(TipoEnvio.ECONOMICO).item(MOUSEPAD, 1);

        IllegalStateException erro = assertThrows(IllegalStateException.class, builder::build);
        assertTrue(erro.getMessage().contains("endereço"));
    }

    @Test
    @DisplayName("Retirada na loja dispensa endereço")
    void retiradaNaLojaDispensaEndereco() {
        Pedido pedido = Pedido.builder()
                .cliente(cliente())
                .entregarEm(enderecoEmSaoPaulo())
                .tipoEnvio(TipoEnvio.RETIRADA_NA_LOJA)
                .item(MOUSEPAD, 1)
                .build();

        assertFalse(pedido.enderecoEntrega().isPresent());
    }

    @Test
    @DisplayName("Quantidade precisa ser maior que zero")
    void quantidadePrecisaSerPositiva() {
        Pedido.Builder builder = Pedido.builder().cliente(cliente());

        assertThrows(IllegalArgumentException.class, () -> builder.item(MOUSEPAD, 0));
    }

    @Test
    @DisplayName("Um pedido pago não pode ser pago de novo")
    void naoPodeSerPagoDuasVezes() {
        Pedido pedido = Pedido.builder().cliente(cliente()).entregarEm(enderecoEmSaoPaulo()).item(MOUSEPAD, 1).build();
        pedido.marcarComoPago("pf_000001");

        assertEquals(StatusPedido.PAGO, pedido.status());
        assertThrows(IllegalStateException.class, () -> pedido.marcarComoPago("pf_000002"));
    }
}
