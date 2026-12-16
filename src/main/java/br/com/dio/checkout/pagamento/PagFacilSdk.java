package br.com.dio.checkout.pagamento;

import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Simula o SDK de uma empresa de pagamentos de terceiros ("PagFácil").
 *
 * <p>Na vida real esta classe viria de uma biblioteca externa que não podemos alterar.
 * Repare que a API dela é bem diferente da nossa: nomes em inglês, valor em centavos
 * ({@code long}), método de pagamento como texto e resposta num {@code Map}.</p>
 *
 * <p>Regra simulada: cobranças acima de R$ 5.000,00 são recusadas por limite.</p>
 */
public class PagFacilSdk {

    public static final long LIMITE_EM_CENTAVOS = 500_000L;

    private final AtomicLong sequencia = new AtomicLong();

    public Map<String, String> createCharge(String payerEmail, long amountInCents, String paymentMethod) {
        if (amountInCents <= 0) {
            throw new IllegalArgumentException("amountInCents must be positive");
        }
        String id = "pf_%06d".formatted(sequencia.incrementAndGet());
        if (amountInCents > LIMITE_EM_CENTAVOS) {
            return Map.of("id", id, "status", "DECLINED", "reason", "limit_exceeded");
        }
        return Map.of("id", id, "status", "PAID", "method", paymentMethod, "payer", payerEmail);
    }
}
