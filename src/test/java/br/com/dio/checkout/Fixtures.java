package br.com.dio.checkout;

import br.com.dio.checkout.dominio.Cliente;
import br.com.dio.checkout.dominio.Endereco;
import br.com.dio.checkout.dominio.Produto;
import br.com.dio.checkout.util.Dinheiro;

/** Dados de exemplo reaproveitados pelos testes. */
public final class Fixtures {

    public static final Produto MOUSEPAD = new Produto("MOUSEPAD-XL", "Mousepad XL", Dinheiro.de("59.90"), Dinheiro.de("0.40"));
    public static final Produto TECLADO = new Produto("TECLADO-MEC", "Teclado mecânico", Dinheiro.de("349.90"), Dinheiro.de("1.10"));
    public static final Produto MONITOR = new Produto("MONITOR-27", "Monitor 27 polegadas", Dinheiro.de("1899.90"), Dinheiro.de("6.50"));

    private Fixtures() {
    }

    public static Cliente cliente() {
        return new Cliente("Ana Souza", "ana@email.com");
    }

    public static Endereco enderecoEmSaoPaulo() {
        return new Endereco("Av. Paulista", "1578", "São Paulo", "SP", "01310-200");
    }

    public static Endereco enderecoNaBahia() {
        return new Endereco("Av. Sete de Setembro", "100", "Salvador", "BA", "40060-000");
    }
}
