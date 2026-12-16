package br.com.dio.checkout.estoque;

import java.util.HashMap;
import java.util.Map;

/** Controle simples de estoque em memória, por SKU. */
public class Estoque {

    private final Map<String, Integer> saldos = new HashMap<>();

    public synchronized void repor(String sku, int quantidade) {
        if (quantidade <= 0) {
            throw new IllegalArgumentException("A quantidade reposta deve ser maior que zero");
        }
        saldos.merge(sku, quantidade, Integer::sum);
    }

    public synchronized int saldoDe(String sku) {
        return saldos.getOrDefault(sku, 0);
    }

    public synchronized boolean temDisponivel(String sku, int quantidade) {
        return saldoDe(sku) >= quantidade;
    }

    public synchronized void baixar(String sku, int quantidade) {
        int saldo = saldoDe(sku);
        if (saldo < quantidade) {
            throw new EstoqueInsuficienteException(sku, quantidade, saldo);
        }
        saldos.put(sku, saldo - quantidade);
    }
}
