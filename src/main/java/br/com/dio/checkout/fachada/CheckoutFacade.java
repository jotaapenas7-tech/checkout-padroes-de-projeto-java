package br.com.dio.checkout.fachada;

import br.com.dio.checkout.dominio.ItemPedido;
import br.com.dio.checkout.dominio.Pedido;
import br.com.dio.checkout.dominio.StatusPedido;
import br.com.dio.checkout.dominio.TipoEnvio;
import br.com.dio.checkout.estoque.Estoque;
import br.com.dio.checkout.estoque.EstoqueInsuficienteException;
import br.com.dio.checkout.eventos.EventoPedido;
import br.com.dio.checkout.eventos.PublicadorDeEventos;
import br.com.dio.checkout.eventos.TipoEvento;
import br.com.dio.checkout.frete.CalculadoraFrete;
import br.com.dio.checkout.frete.CotacaoFrete;
import br.com.dio.checkout.pagamento.GatewayPagamento;
import br.com.dio.checkout.pagamento.MetodoPagamento;
import br.com.dio.checkout.pagamento.PagamentoRecusadoException;
import br.com.dio.checkout.pagamento.ResultadoPagamento;
import br.com.dio.checkout.repositorio.PedidoRepository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * <h2>Padrão Facade (estrutural)</h2>
 *
 * Finalizar uma compra envolve vários subsistemas: estoque, frete, pagamento,
 * armazenamento e eventos. Esta classe oferece uma porta de entrada simples,
 * {@link #finalizarCompra(Pedido, MetodoPagamento)}, e esconde a ordem correta das chamadas.
 *
 * <p>Quem usa o checkout (uma tela, uma API REST, um teste) chama um método só e recebe
 * um {@link Recibo}, sem precisar conhecer como cada parte funciona por dentro.</p>
 *
 * <p>As dependências chegam pelo construtor (injeção de dependência), o que facilita
 * trocar implementações e testar.</p>
 */
public class CheckoutFacade {

    private final Map<TipoEnvio, CalculadoraFrete> calculadorasDeFrete = new EnumMap<>(TipoEnvio.class);
    private final GatewayPagamento gatewayPagamento;
    private final Estoque estoque;
    private final PedidoRepository repositorio;
    private final PublicadorDeEventos eventos;

    public CheckoutFacade(Collection<? extends CalculadoraFrete> calculadorasDeFrete,
                          GatewayPagamento gatewayPagamento,
                          Estoque estoque,
                          PedidoRepository repositorio,
                          PublicadorDeEventos eventos) {
        for (CalculadoraFrete calculadora : calculadorasDeFrete) {
            CalculadoraFrete anterior = this.calculadorasDeFrete.putIfAbsent(calculadora.tipo(), calculadora);
            if (anterior != null) {
                throw new IllegalArgumentException("Mais de uma calculadora de frete para " + calculadora.tipo());
            }
        }
        this.gatewayPagamento = Objects.requireNonNull(gatewayPagamento);
        this.estoque = Objects.requireNonNull(estoque);
        this.repositorio = Objects.requireNonNull(repositorio);
        this.eventos = Objects.requireNonNull(eventos);
    }

    /** Calcula o frete do pedido usando a estratégia correspondente ao tipo de envio escolhido. */
    public CotacaoFrete cotarFrete(Pedido pedido) {
        CalculadoraFrete calculadora = calculadorasDeFrete.get(pedido.tipoEnvio());
        if (calculadora == null) {
            throw new IllegalStateException("Envio " + pedido.tipoEnvio().descricao() + " não está disponível");
        }
        return calculadora.cotar(pedido);
    }

    /**
     * Executa todo o fluxo de compra:
     * <ol>
     *   <li>confere o estoque;</li>
     *   <li>calcula o frete (Strategy);</li>
     *   <li>cobra o cliente pelo gateway (Adapter);</li>
     *   <li>atualiza e salva o pedido;</li>
     *   <li>publica o evento para os observadores (Observer).</li>
     * </ol>
     *
     * @throws EstoqueInsuficienteException se algum item não tiver estoque (nada é cobrado)
     * @throws PagamentoRecusadoException   se a operadora recusar o pagamento
     */
    public Recibo finalizarCompra(Pedido pedido, MetodoPagamento metodo) {
        Objects.requireNonNull(pedido, "O pedido é obrigatório");
        Objects.requireNonNull(metodo, "O método de pagamento é obrigatório");
        if (pedido.status() != StatusPedido.AGUARDANDO_PAGAMENTO) {
            // Evita cobrar o cliente duas vezes pelo mesmo pedido.
            throw new IllegalStateException("O pedido " + pedido.numero() + " já foi processado (status: " + pedido.status() + ")");
        }

        verificarEstoque(pedido);
        CotacaoFrete frete = cotarFrete(pedido);
        BigDecimal total = pedido.subtotal().add(frete.valor());

        ResultadoPagamento pagamento = gatewayPagamento.cobrar(pedido.cliente(), total, metodo);
        if (!pagamento.aprovado()) {
            pedido.marcarComoRecusado();
            repositorio.salvar(pedido);
            eventos.publicar(EventoPedido.de(TipoEvento.PAGAMENTO_RECUSADO, pedido));
            throw new PagamentoRecusadoException(pedido.numero(), pagamento.mensagem());
        }

        pedido.marcarComoPago(pagamento.codigoTransacao());
        repositorio.salvar(pedido);
        eventos.publicar(EventoPedido.de(TipoEvento.PEDIDO_CONFIRMADO, pedido));

        return new Recibo(pedido.numero(), pedido.subtotal(), frete, total, metodo, pagamento.codigoTransacao());
    }

    private void verificarEstoque(Pedido pedido) {
        for (ItemPedido item : pedido.itens()) {
            String sku = item.produto().sku();
            if (!estoque.temDisponivel(sku, item.quantidade())) {
                throw new EstoqueInsuficienteException(sku, item.quantidade(), estoque.saldoDe(sku));
            }
        }
    }
}
