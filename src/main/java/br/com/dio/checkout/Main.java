package br.com.dio.checkout;

import br.com.dio.checkout.config.ConfiguracaoLoja;
import br.com.dio.checkout.dominio.Cliente;
import br.com.dio.checkout.dominio.Endereco;
import br.com.dio.checkout.dominio.Pedido;
import br.com.dio.checkout.dominio.Produto;
import br.com.dio.checkout.dominio.TipoEnvio;
import br.com.dio.checkout.estoque.BaixaDeEstoque;
import br.com.dio.checkout.estoque.Estoque;
import br.com.dio.checkout.estoque.EstoqueInsuficienteException;
import br.com.dio.checkout.eventos.LogDeAuditoria;
import br.com.dio.checkout.eventos.NotificacaoPorEmail;
import br.com.dio.checkout.eventos.PublicadorDeEventos;
import br.com.dio.checkout.fachada.CheckoutFacade;
import br.com.dio.checkout.fachada.Recibo;
import br.com.dio.checkout.frete.CotacaoFrete;
import br.com.dio.checkout.frete.FreteEconomico;
import br.com.dio.checkout.frete.FreteExpresso;
import br.com.dio.checkout.frete.RetiradaNaLoja;
import br.com.dio.checkout.pagamento.MetodoPagamento;
import br.com.dio.checkout.pagamento.PagFacilAdapter;
import br.com.dio.checkout.pagamento.PagFacilSdk;
import br.com.dio.checkout.pagamento.PagamentoRecusadoException;
import br.com.dio.checkout.repositorio.PedidoRepositoryEmMemoria;
import br.com.dio.checkout.util.Dinheiro;

import java.util.List;

/**
 * Demonstração do checkout. Aqui as dependências são criadas e ligadas umas às outras
 * (é o que um framework como o Spring faria automaticamente) e alguns cenários de compra
 * são executados.
 */
public class Main {

    private static final Produto FONE = new Produto("FONE-BT", "Fone Bluetooth", Dinheiro.de("189.90"), Dinheiro.de("0.25"));
    private static final Produto TECLADO = new Produto("TECLADO-MEC", "Teclado mecânico", Dinheiro.de("349.90"), Dinheiro.de("1.10"));
    private static final Produto MOUSEPAD = new Produto("MOUSEPAD-XL", "Mousepad XL", Dinheiro.de("59.90"), Dinheiro.de("0.40"));
    private static final Produto MONITOR = new Produto("MONITOR-27", "Monitor 27 polegadas", Dinheiro.de("1899.90"), Dinheiro.de("6.50"));
    private static final Produto CADEIRA = new Produto("CADEIRA-ERGO", "Cadeira ergonômica", Dinheiro.de("2499.00"), Dinheiro.de("18.00"));

    public static void main(String[] args) {
        ConfiguracaoLoja loja = ConfiguracaoLoja.getInstancia();

        // ---- Montagem das dependências ----
        Estoque estoque = new Estoque();
        estoque.repor(FONE.sku(), 10);
        estoque.repor(TECLADO.sku(), 5);
        estoque.repor(MOUSEPAD.sku(), 20);
        estoque.repor(MONITOR.sku(), 3);
        estoque.repor(CADEIRA.sku(), 2);

        LogDeAuditoria auditoria = new LogDeAuditoria();
        PublicadorDeEventos eventos = new PublicadorDeEventos();
        eventos.inscrever(new NotificacaoPorEmail(msg -> System.out.println("  " + msg)));
        eventos.inscrever(new BaixaDeEstoque(estoque));
        eventos.inscrever(auditoria);

        PedidoRepositoryEmMemoria repositorio = new PedidoRepositoryEmMemoria();
        CheckoutFacade checkout = new CheckoutFacade(
                List.of(new FreteEconomico(), new FreteExpresso(), new RetiradaNaLoja()),
                new PagFacilAdapter(new PagFacilSdk()),
                estoque,
                repositorio,
                eventos);

        titulo(loja.nomeLoja() + " | envios a partir de " + loja.ufOrigem()
                + " | frete econômico grátis acima de " + Dinheiro.formatar(loja.valorMinimoFreteGratis()));

        // ---- Strategy: o mesmo carrinho com três formas de envio ----
        titulo("1) Cotação de frete para o mesmo carrinho (1 Mousepad XL, entrega em Salvador/BA)");
        Cliente ana = new Cliente("Ana Souza", "ana@email.com");
        Endereco salvador = new Endereco("Av. Sete de Setembro", "100", "Salvador", "BA", "40060-000");
        for (TipoEnvio tipo : TipoEnvio.values()) {
            Pedido simulacao = Pedido.builder().cliente(ana).entregarEm(salvador).tipoEnvio(tipo).item(MOUSEPAD, 1).build();
            CotacaoFrete cotacao = checkout.cotarFrete(simulacao);
            System.out.printf("  %-18s %-10s %s%n", tipo.descricao(), Dinheiro.formatar(cotacao.valor()),
                    cotacao.prazoFormatado());
        }

        // ---- Compras aprovadas ----
        titulo("2) Compra com frete grátis (econômico para o RJ, Pix)");
        Pedido pedidoAna = Pedido.builder()
                .cliente(ana)
                .entregarEm(new Endereco("Rua das Laranjeiras", "45", "Rio de Janeiro", "RJ", "22240-003"))
                .tipoEnvio(TipoEnvio.ECONOMICO)
                .item(FONE, 1)
                .item(MOUSEPAD, 1)
                .build();
        finalizar(checkout, pedidoAna, MetodoPagamento.PIX);

        titulo("3) Compra com frete expresso dentro de SP (cartão)");
        Pedido pedidoBruno = Pedido.builder()
                .cliente(new Cliente("Bruno Lima", "bruno@email.com"))
                .entregarEm(new Endereco("Av. Paulista", "1578", "São Paulo", "SP", "01310-200"))
                .tipoEnvio(TipoEnvio.EXPRESSO)
                .item(MOUSEPAD, 1)
                .item(MOUSEPAD, 1) // o Builder junta itens repetidos
                .build();
        finalizar(checkout, pedidoBruno, MetodoPagamento.CARTAO_DE_CREDITO);

        titulo("4) Retirada na loja (boleto)");
        Pedido pedidoCarla = Pedido.builder()
                .cliente(new Cliente("Carla Mendes", "carla@email.com"))
                .tipoEnvio(TipoEnvio.RETIRADA_NA_LOJA)
                .item(TECLADO, 1)
                .build();
        finalizar(checkout, pedidoCarla, MetodoPagamento.BOLETO);

        // ---- Falhas tratadas ----
        titulo("5) Pagamento recusado pela operadora (acima do limite)");
        Pedido pedidoDiego = Pedido.builder()
                .cliente(new Cliente("Diego Rocha", "diego@email.com"))
                .entregarEm(new Endereco("Rua da Bahia", "1200", "Belo Horizonte", "MG", "30160-011"))
                .item(MONITOR, 2)
                .item(CADEIRA, 1)
                .build();
        finalizar(checkout, pedidoDiego, MetodoPagamento.CARTAO_DE_CREDITO);

        titulo("6) Estoque insuficiente (nada é cobrado)");
        Pedido pedidoElisa = Pedido.builder()
                .cliente(new Cliente("Elisa Prado", "elisa@email.com"))
                .entregarEm(new Endereco("Rua XV de Novembro", "300", "Curitiba", "PR", "80020-310"))
                .item(CADEIRA, 3)
                .build();
        finalizar(checkout, pedidoElisa, MetodoPagamento.PIX);

        // ---- Resultado final ----
        titulo("Estoque depois das compras");
        for (Produto produto : List.of(FONE, TECLADO, MOUSEPAD, MONITOR, CADEIRA)) {
            System.out.printf("  %-22s %d un.%n", produto.nome(), estoque.saldoDe(produto.sku()));
        }

        titulo("Log de auditoria (" + repositorio.listarTodos().size() + " pedidos salvos)");
        auditoria.registros().forEach(registro -> System.out.println("  " + registro));
    }

    private static void finalizar(CheckoutFacade checkout, Pedido pedido, MetodoPagamento metodo) {
        try {
            Recibo recibo = checkout.finalizarCompra(pedido, metodo);
            System.out.println(recibo.formatado().indent(2).stripTrailing());
        } catch (PagamentoRecusadoException | EstoqueInsuficienteException e) {
            System.out.println("  [não finalizado] " + e.getMessage());
        }
    }

    private static void titulo(String texto) {
        System.out.println();
        System.out.println("== " + texto);
    }
}
