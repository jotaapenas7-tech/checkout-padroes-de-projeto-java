package br.com.dio.checkout.pagamento;

import br.com.dio.checkout.dominio.Cliente;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Objects;

/**
 * <h2>Padrão Adapter (estrutural)</h2>
 *
 * O checkout espera um {@link GatewayPagamento}, mas o SDK da PagFácil tem outra
 * interface ({@link PagFacilSdk#createCharge}). Este adaptador implementa a nossa
 * interface e traduz a chamada: converte reais em centavos, o enum em código de texto
 * e a resposta em {@link ResultadoPagamento}.
 *
 * <p>Vantagem: o resto do sistema não sabe que a PagFácil existe. Se a loja trocar de
 * empresa de pagamento, basta escrever outro adaptador.</p>
 */
public class PagFacilAdapter implements GatewayPagamento {

    private final PagFacilSdk sdk;

    public PagFacilAdapter(PagFacilSdk sdk) {
        this.sdk = Objects.requireNonNull(sdk);
    }

    @Override
    public ResultadoPagamento cobrar(Cliente cliente, BigDecimal valor, MetodoPagamento metodo) {
        long centavos = emCentavos(valor);
        Map<String, String> resposta = sdk.createCharge(cliente.email(), centavos, codigoNaPagFacil(metodo));

        String idTransacao = resposta.get("id");
        if ("PAID".equals(resposta.get("status"))) {
            return ResultadoPagamento.aprovado(idTransacao);
        }
        return ResultadoPagamento.recusado(idTransacao, traduzirMotivo(resposta.get("reason")));
    }

    static long emCentavos(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact();
    }

    private static String codigoNaPagFacil(MetodoPagamento metodo) {
        return switch (metodo) {
            case PIX -> "pix";
            case CARTAO_DE_CREDITO -> "credit_card";
            case BOLETO -> "bank_slip";
        };
    }

    private static String traduzirMotivo(String motivo) {
        if ("limit_exceeded".equals(motivo)) {
            return "Valor acima do limite aceito pela operadora";
        }
        return "Pagamento recusado pela operadora";
    }
}
