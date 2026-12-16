package br.com.dio.checkout.dominio;

import br.com.dio.checkout.util.Dinheiro;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Pedido de compra.
 *
 * <h2>Padrão Builder (criacional)</h2>
 *
 * Um pedido tem várias partes (cliente, itens, tipo de envio e, às vezes, endereço) e
 * regras que dependem da combinação delas: por exemplo, o endereço só é obrigatório se
 * o envio não for retirada na loja. Com um construtor comum teríamos uma lista longa de
 * parâmetros, fácil de passar na ordem errada. O {@link Builder} monta o pedido passo a
 * passo, de forma legível, e só entrega o objeto depois de validar tudo em {@link Builder#build()}.
 * Assim nunca existe um {@code Pedido} pela metade.
 */
public final class Pedido {

    private final String numero;
    private final Cliente cliente;
    private final Endereco enderecoEntrega;
    private final List<ItemPedido> itens;
    private final TipoEnvio tipoEnvio;
    private final LocalDateTime criadoEm;

    private StatusPedido status;
    private String codigoTransacao;

    private Pedido(Builder builder) {
        this.numero = "PED-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.cliente = builder.cliente;
        // Na retirada na loja o endereço não é usado, então nem é guardado.
        this.enderecoEntrega = builder.tipoEnvio.exigeEndereco() ? builder.enderecoEntrega : null;
        this.itens = List.copyOf(builder.itens.values());
        this.tipoEnvio = builder.tipoEnvio;
        this.criadoEm = LocalDateTime.now();
        this.status = StatusPedido.AGUARDANDO_PAGAMENTO;
    }

    public static Builder builder() {
        return new Builder();
    }

    public BigDecimal subtotal() {
        return Dinheiro.arredondar(itens.stream()
                .map(ItemPedido::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    public BigDecimal pesoTotalKg() {
        return itens.stream()
                .map(ItemPedido::pesoTotalKg)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public int quantidadeDeItens() {
        return itens.stream().mapToInt(ItemPedido::quantidade).sum();
    }

    public void marcarComoPago(String codigoTransacao) {
        exigirAguardandoPagamento();
        if (codigoTransacao == null || codigoTransacao.isBlank()) {
            throw new IllegalArgumentException("O código da transação é obrigatório");
        }
        this.codigoTransacao = codigoTransacao;
        this.status = StatusPedido.PAGO;
    }

    public void marcarComoRecusado() {
        exigirAguardandoPagamento();
        this.status = StatusPedido.PAGAMENTO_RECUSADO;
    }

    private void exigirAguardandoPagamento() {
        if (status != StatusPedido.AGUARDANDO_PAGAMENTO) {
            throw new IllegalStateException("O pedido " + numero + " já foi processado (status: " + status + ")");
        }
    }

    public String numero() {
        return numero;
    }

    public Cliente cliente() {
        return cliente;
    }

    public Optional<Endereco> enderecoEntrega() {
        return Optional.ofNullable(enderecoEntrega);
    }

    public List<ItemPedido> itens() {
        return itens;
    }

    public TipoEnvio tipoEnvio() {
        return tipoEnvio;
    }

    public LocalDateTime criadoEm() {
        return criadoEm;
    }

    public StatusPedido status() {
        return status;
    }

    public Optional<String> codigoTransacao() {
        return Optional.ofNullable(codigoTransacao);
    }

    @Override
    public String toString() {
        return "Pedido[" + numero + ", " + cliente.nome() + ", " + quantidadeDeItens() + " item(ns), " + status + "]";
    }

    public static final class Builder {

        private Cliente cliente;
        private Endereco enderecoEntrega;
        private TipoEnvio tipoEnvio = TipoEnvio.ECONOMICO;
        private final Map<String, ItemPedido> itens = new LinkedHashMap<>();

        private Builder() {
        }

        public Builder cliente(Cliente cliente) {
            this.cliente = cliente;
            return this;
        }

        public Builder entregarEm(Endereco endereco) {
            this.enderecoEntrega = endereco;
            return this;
        }

        public Builder tipoEnvio(TipoEnvio tipoEnvio) {
            this.tipoEnvio = Objects.requireNonNull(tipoEnvio, "O tipo de envio é obrigatório");
            return this;
        }

        /** Adiciona um item. Se o mesmo produto (SKU) for adicionado de novo, as quantidades são somadas. */
        public Builder item(Produto produto, int quantidade) {
            ItemPedido novo = new ItemPedido(produto, quantidade);
            itens.merge(produto.sku(), novo, ItemPedido::somar);
            return this;
        }

        public Pedido build() {
            List<String> erros = new ArrayList<>();
            if (cliente == null) {
                erros.add("informe o cliente");
            }
            if (itens.isEmpty()) {
                erros.add("adicione pelo menos um item");
            }
            if (tipoEnvio.exigeEndereco() && enderecoEntrega == null) {
                erros.add("informe o endereço de entrega para envio " + tipoEnvio.descricao());
            }
            if (!erros.isEmpty()) {
                throw new IllegalStateException("Pedido inválido: " + String.join("; ", erros));
            }
            return new Pedido(this);
        }
    }
}
