package br.com.dio.checkout.fachada;

import br.com.dio.checkout.dominio.Pedido;
import br.com.dio.checkout.dominio.StatusPedido;
import br.com.dio.checkout.dominio.TipoEnvio;
import br.com.dio.checkout.estoque.BaixaDeEstoque;
import br.com.dio.checkout.estoque.Estoque;
import br.com.dio.checkout.estoque.EstoqueInsuficienteException;
import br.com.dio.checkout.eventos.LogDeAuditoria;
import br.com.dio.checkout.eventos.NotificacaoPorEmail;
import br.com.dio.checkout.eventos.PublicadorDeEventos;
import br.com.dio.checkout.frete.FreteEconomico;
import br.com.dio.checkout.frete.FreteExpresso;
import br.com.dio.checkout.frete.RetiradaNaLoja;
import br.com.dio.checkout.pagamento.GatewayPagamento;
import br.com.dio.checkout.pagamento.MetodoPagamento;
import br.com.dio.checkout.pagamento.PagFacilAdapter;
import br.com.dio.checkout.pagamento.PagFacilSdk;
import br.com.dio.checkout.pagamento.PagamentoRecusadoException;
import br.com.dio.checkout.pagamento.ResultadoPagamento;
import br.com.dio.checkout.repositorio.PedidoRepositoryEmMemoria;
import br.com.dio.checkout.util.Dinheiro;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static br.com.dio.checkout.Fixtures.MONITOR;
import static br.com.dio.checkout.Fixtures.MOUSEPAD;
import static br.com.dio.checkout.Fixtures.TECLADO;
import static br.com.dio.checkout.Fixtures.cliente;
import static br.com.dio.checkout.Fixtures.enderecoEmSaoPaulo;
import static br.com.dio.checkout.Fixtures.enderecoNaBahia;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CheckoutFacadeTest {

    private Estoque estoque;
    private PedidoRepositoryEmMemoria repositorio;
    private PublicadorDeEventos eventos;
    private NotificacaoPorEmail email;
    private LogDeAuditoria auditoria;

    @BeforeEach
    void preparar() {
        estoque = new Estoque();
        estoque.repor(MOUSEPAD.sku(), 10);
        estoque.repor(TECLADO.sku(), 1);
        estoque.repor(MONITOR.sku(), 5);

        repositorio = new PedidoRepositoryEmMemoria();
        email = new NotificacaoPorEmail(mensagem -> { });
        auditoria = new LogDeAuditoria();
        eventos = new PublicadorDeEventos();
        eventos.inscrever(email);
        eventos.inscrever(new BaixaDeEstoque(estoque));
        eventos.inscrever(auditoria);
    }

    private CheckoutFacade checkoutCom(GatewayPagamento gateway) {
        return new CheckoutFacade(
                List.of(new FreteEconomico(), new FreteExpresso(), new RetiradaNaLoja()),
                gateway, estoque, repositorio, eventos);
    }

    @Test
    @DisplayName("Facade: compra aprovada calcula total, salva, baixa estoque e avisa o cliente")
    void compraAprovada() {
        CheckoutFacade checkout = checkoutCom(new PagFacilAdapter(new PagFacilSdk()));
        Pedido pedido = Pedido.builder()
                .cliente(cliente())
                .entregarEm(enderecoNaBahia())
                .tipoEnvio(TipoEnvio.EXPRESSO)
                .item(MOUSEPAD, 2)
                .build();

        Recibo recibo = checkout.finalizarCompra(pedido, MetodoPagamento.PIX);

        assertEquals(Dinheiro.de("119.80"), recibo.subtotal());
        assertEquals(Dinheiro.de("43.20"), recibo.frete().valor()); // 25,00 + 0,80 kg x 4,00 + 15,00
        assertEquals(Dinheiro.de("163.00"), recibo.total());
        assertEquals("pf_000001", recibo.codigoTransacao());

        assertEquals(StatusPedido.PAGO, pedido.status());
        assertTrue(repositorio.buscarPorNumero(pedido.numero()).isPresent());
        assertEquals(8, estoque.saldoDe(MOUSEPAD.sku()));
        assertEquals(1, email.enviados().size());
        assertEquals(1, auditoria.registros().size());
    }

    @Test
    @DisplayName("Facade: sem estoque a compra para antes de cobrar o cliente")
    void semEstoqueNaoCobra() {
        AtomicInteger cobrancas = new AtomicInteger();
        CheckoutFacade checkout = checkoutCom((cliente, valor, metodo) -> {
            cobrancas.incrementAndGet();
            return ResultadoPagamento.aprovado("nao-deveria-acontecer");
        });
        Pedido pedido = Pedido.builder().cliente(cliente()).tipoEnvio(TipoEnvio.RETIRADA_NA_LOJA).item(TECLADO, 2).build();

        assertThrows(EstoqueInsuficienteException.class, () -> checkout.finalizarCompra(pedido, MetodoPagamento.PIX));

        assertEquals(0, cobrancas.get());
        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, pedido.status());
        assertTrue(repositorio.listarTodos().isEmpty());
        assertTrue(email.enviados().isEmpty());
    }

    @Test
    @DisplayName("Facade: pagamento recusado marca o pedido e não mexe no estoque")
    void pagamentoRecusado() {
        CheckoutFacade checkout = checkoutCom(
                (cliente, valor, metodo) -> ResultadoPagamento.recusado("pf_x", "Cartão sem limite"));
        Pedido pedido = Pedido.builder().cliente(cliente()).entregarEm(enderecoEmSaoPaulo()).item(MONITOR, 1).build();

        PagamentoRecusadoException erro = assertThrows(PagamentoRecusadoException.class,
                () -> checkout.finalizarCompra(pedido, MetodoPagamento.CARTAO_DE_CREDITO));

        assertTrue(erro.getMessage().contains("Cartão sem limite"));
        assertEquals(StatusPedido.PAGAMENTO_RECUSADO, pedido.status());
        assertEquals(5, estoque.saldoDe(MONITOR.sku()));
        assertTrue(repositorio.buscarPorNumero(pedido.numero()).isPresent());
        assertTrue(email.enviados().get(0).contains("não foi aprovado"));
    }

    @Test
    @DisplayName("Facade: o mesmo pedido nunca é cobrado duas vezes")
    void naoCobraDuasVezes() {
        AtomicInteger cobrancas = new AtomicInteger();
        CheckoutFacade checkout = checkoutCom((cliente, valor, metodo) ->
                ResultadoPagamento.aprovado("pf_" + cobrancas.incrementAndGet()));
        Pedido pedido = Pedido.builder().cliente(cliente()).entregarEm(enderecoEmSaoPaulo()).item(MOUSEPAD, 1).build();

        checkout.finalizarCompra(pedido, MetodoPagamento.PIX);

        assertThrows(IllegalStateException.class, () -> checkout.finalizarCompra(pedido, MetodoPagamento.PIX));
        assertEquals(1, cobrancas.get());
    }

    @Test
    @DisplayName("Facade: tipo de envio sem estratégia cadastrada é recusado")
    void envioSemEstrategia() {
        CheckoutFacade soRetirada = new CheckoutFacade(List.of(new RetiradaNaLoja()),
                new PagFacilAdapter(new PagFacilSdk()), estoque, repositorio, eventos);
        Pedido pedido = Pedido.builder().cliente(cliente()).entregarEm(enderecoEmSaoPaulo()).item(MOUSEPAD, 1).build();

        assertThrows(IllegalStateException.class, () -> soRetirada.cotarFrete(pedido));
        assertFalse(repositorio.buscarPorNumero(pedido.numero()).isPresent());
    }

    @Test
    @DisplayName("Facade: duas estratégias para o mesmo tipo de envio é erro de configuração")
    void estrategiaDuplicada() {
        assertThrows(IllegalArgumentException.class, () -> new CheckoutFacade(
                List.of(new FreteEconomico(), new FreteEconomico()),
                new PagFacilAdapter(new PagFacilSdk()), estoque, repositorio, eventos));
    }
}
