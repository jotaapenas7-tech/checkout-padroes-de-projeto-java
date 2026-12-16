package br.com.dio.checkout.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Utilitário para trabalhar com valores em reais (sempre com 2 casas decimais).
 */
public final class Dinheiro {

    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private static final DecimalFormatSymbols SIMBOLOS_PT_BR =
            DecimalFormatSymbols.getInstance(Locale.forLanguageTag("pt-BR"));

    private Dinheiro() {
    }

    public static BigDecimal de(String valor) {
        return arredondar(new BigDecimal(valor));
    }

    public static BigDecimal arredondar(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    /** Formata no padrão brasileiro, por exemplo: {@code R$ 1.234,56}. */
    public static String formatar(BigDecimal valor) {
        // DecimalFormat não é thread-safe, por isso uma instância nova a cada chamada.
        DecimalFormat formato = new DecimalFormat("#,##0.00", SIMBOLOS_PT_BR);
        return "R$ " + formato.format(valor);
    }
}
