package br.com.dio.checkout.eventos;

import br.com.dio.checkout.dominio.Pedido;
import br.com.dio.checkout.estoque.BaixaDeEstoque;
import br.com.dio.checkout.estoque.Estoque;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static br.com.dio.checkout.Fixtures.MOUSEPAD;
import static br.com.dio.checkout.Fixtures.cliente;
import static br.com.dio.checkout.Fixtures.enderecoEmSaoPaulo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PublicadorDeEventosTest {

    private PublicadorDeEventos publicador;
    private Pedido pedido;

    @BeforeEach
    void preparar() {
        publicador = new PublicadorDeEventos();
        pedido = Pedido.builder().cliente(cliente()).entregarEm(enderecoEmSaoPaulo()).item(MOUSEPAD, 2).build();
    }

    @Test
    @DisplayName("Observer: todos os inscritos são avisados, na ordem de inscrição")
    void avisaTodosOsInscritos() {
        List<String> chamadas = new ArrayList<>();
        publicador.inscrever(evento -> chamadas.add("primeiro:" + evento.tipo()));
        publicador.inscrever(evento -> chamadas.add("segundo:" + evento.tipo()));

        publicador.publicar(EventoPedido.de(TipoEvento.PEDIDO_CONFIRMADO, pedido));

        assertEquals(List.of("primeiro:PEDIDO_CONFIRMADO", "segundo:PEDIDO_CONFIRMADO"), chamadas);
    }

    @Test
    @DisplayName("Observer: quem cancela a inscrição deixa de ser avisado")
    void cancelarInscricao() {
        List<TipoEvento> recebidos = new ArrayList<>();
        PedidoObserver observador = evento -> recebidos.add(evento.tipo());
        publicador.inscrever(observador);
        publicador.cancelarInscricao(observador);

        publicador.publicar(EventoPedido.de(TipoEvento.PEDIDO_CONFIRMADO, pedido));

        assertTrue(recebidos.isEmpty());
        assertEquals(0, publicador.totalDeObservadores());
    }

    @Test
    @DisplayName("Baixa de estoque só reage a pedido confirmado")
    void baixaDeEstoqueSoComPedidoConfirmado() {
        Estoque estoque = new Estoque();
        estoque.repor(MOUSEPAD.sku(), 10);
        publicador.inscrever(new BaixaDeEstoque(estoque));

        publicador.publicar(EventoPedido.de(TipoEvento.PAGAMENTO_RECUSADO, pedido));
        assertEquals(10, estoque.saldoDe(MOUSEPAD.sku()));

        publicador.publicar(EventoPedido.de(TipoEvento.PEDIDO_CONFIRMADO, pedido));
        assertEquals(8, estoque.saldoDe(MOUSEPAD.sku()));
    }

    @Test
    @DisplayName("Notificação por e-mail usa o primeiro nome e o número do pedido")
    void emailPersonalizado() {
        List<String> saida = new ArrayList<>();
        NotificacaoPorEmail email = new NotificacaoPorEmail(saida::add);
        publicador.inscrever(email);

        publicador.publicar(EventoPedido.de(TipoEvento.PEDIDO_CONFIRMADO, pedido));

        assertEquals(1, saida.size());
        String mensagem = saida.get(0);
        assertTrue(mensagem.startsWith("[E-MAIL para ana@email.com]"));
        assertTrue(mensagem.contains("Oi, Ana!"));
        assertTrue(mensagem.contains(pedido.numero()));
        assertEquals(saida, email.enviados());
    }
}
