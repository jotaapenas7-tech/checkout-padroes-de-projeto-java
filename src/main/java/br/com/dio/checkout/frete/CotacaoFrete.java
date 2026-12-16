package br.com.dio.checkout.frete;

import br.com.dio.checkout.dominio.TipoEnvio;
import br.com.dio.checkout.util.Dinheiro;

import java.math.BigDecimal;
import java.util.Objects;

public record CotacaoFrete(TipoEnvio tipo, BigDecimal valor, int prazoDiasUteis) {

    public CotacaoFrete {
        Objects.requireNonNull(tipo, "O tipo de envio é obrigatório");
        Objects.requireNonNull(valor, "O valor do frete é obrigatório");
        if (valor.signum() < 0) {
            throw new IllegalArgumentException("O frete não pode ser negativo");
        }
        if (prazoDiasUteis < 0) {
            throw new IllegalArgumentException("O prazo não pode ser negativo");
        }
        valor = Dinheiro.arredondar(valor);
    }

    public boolean gratis() {
        return valor.signum() == 0;
    }

    public String prazoFormatado() {
        return prazoDiasUteis == 1 ? "1 dia útil" : prazoDiasUteis + " dias úteis";
    }

    public String descricao() {
        return tipo.descricao() + ", " + prazoFormatado();
    }
}
