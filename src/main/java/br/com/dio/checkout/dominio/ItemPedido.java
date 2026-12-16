package br.com.dio.checkout.dominio;

import java.math.BigDecimal;
import java.util.Objects;

public record ItemPedido(Produto produto, int quantidade) {

    public ItemPedido {
        Objects.requireNonNull(produto, "O produto do item é obrigatório");
        if (quantidade <= 0) {
            throw new IllegalArgumentException("A quantidade deve ser maior que zero");
        }
    }

    public BigDecimal subtotal() {
        return produto.preco().multiply(BigDecimal.valueOf(quantidade));
    }

    public BigDecimal pesoTotalKg() {
        return produto.pesoKg().multiply(BigDecimal.valueOf(quantidade));
    }

    ItemPedido somar(ItemPedido outro) {
        return new ItemPedido(produto, quantidade + outro.quantidade);
    }
}
