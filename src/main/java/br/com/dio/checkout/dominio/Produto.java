package br.com.dio.checkout.dominio;

import br.com.dio.checkout.util.Dinheiro;

import java.math.BigDecimal;
import java.util.Objects;

public record Produto(String sku, String nome, BigDecimal preco, BigDecimal pesoKg) {

    public Produto {
        if (sku == null || sku.isBlank()) {
            throw new IllegalArgumentException("O SKU do produto é obrigatório");
        }
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome do produto é obrigatório");
        }
        Objects.requireNonNull(preco, "O preço do produto é obrigatório");
        Objects.requireNonNull(pesoKg, "O peso do produto é obrigatório");
        if (preco.signum() <= 0) {
            throw new IllegalArgumentException("O preço do produto deve ser maior que zero");
        }
        if (pesoKg.signum() < 0) {
            throw new IllegalArgumentException("O peso do produto não pode ser negativo");
        }
        preco = Dinheiro.arredondar(preco);
    }
}
