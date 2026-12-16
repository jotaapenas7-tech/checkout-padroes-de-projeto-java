package br.com.dio.checkout.pagamento;

import br.com.dio.checkout.util.Dinheiro;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static br.com.dio.checkout.Fixtures.cliente;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PagFacilAdapterTest {

    @Test
    @DisplayName("Adapter traduz reais para centavos e o enum para o código da PagFácil")
    void traduzAChamadaParaOSdk() {
        SdkEspiao sdk = new SdkEspiao();
        GatewayPagamento gateway = new PagFacilAdapter(sdk);

        gateway.cobrar(cliente(), Dinheiro.de("148.00"), MetodoPagamento.CARTAO_DE_CREDITO);

        assertEquals("ana@email.com", sdk.ultimoEmail);
        assertEquals(14_800L, sdk.ultimoValorEmCentavos);
        assertEquals("credit_card", sdk.ultimoMetodo);
    }

    @Test
    @DisplayName("Adapter converte a resposta PAID em pagamento aprovado")
    void respostaPagaViraAprovado() {
        GatewayPagamento gateway = new PagFacilAdapter(new PagFacilSdk());

        ResultadoPagamento resultado = gateway.cobrar(cliente(), Dinheiro.de("5000.00"), MetodoPagamento.PIX);

        assertTrue(resultado.aprovado());
        assertEquals("pf_000001", resultado.codigoTransacao());
    }

    @Test
    @DisplayName("Adapter converte a resposta DECLINED em pagamento recusado com motivo em português")
    void respostaRecusadaViraRecusado() {
        GatewayPagamento gateway = new PagFacilAdapter(new PagFacilSdk());

        ResultadoPagamento resultado = gateway.cobrar(cliente(), Dinheiro.de("5000.01"), MetodoPagamento.PIX);

        assertFalse(resultado.aprovado());
        assertEquals("Valor acima do limite aceito pela operadora", resultado.mensagem());
    }

    @Test
    @DisplayName("Conversão para centavos arredonda meio centavo para cima")
    void arredondaParaCentavos() {
        assertEquals(1_001L, PagFacilAdapter.emCentavos(new BigDecimal("10.005")));
        assertEquals(990L, PagFacilAdapter.emCentavos(new BigDecimal("9.9")));
    }

    /** SDK falso que só guarda os argumentos recebidos. */
    private static final class SdkEspiao extends PagFacilSdk {
        String ultimoEmail;
        long ultimoValorEmCentavos;
        String ultimoMetodo;

        @Override
        public Map<String, String> createCharge(String payerEmail, long amountInCents, String paymentMethod) {
            ultimoEmail = payerEmail;
            ultimoValorEmCentavos = amountInCents;
            ultimoMetodo = paymentMethod;
            return Map.of("id", "pf_teste", "status", "PAID");
        }
    }
}
