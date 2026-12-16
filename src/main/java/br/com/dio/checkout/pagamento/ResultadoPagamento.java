package br.com.dio.checkout.pagamento;

public record ResultadoPagamento(boolean aprovado, String codigoTransacao, String mensagem) {

    public static ResultadoPagamento aprovado(String codigoTransacao) {
        return new ResultadoPagamento(true, codigoTransacao, "Pagamento aprovado");
    }

    public static ResultadoPagamento recusado(String codigoTransacao, String motivo) {
        return new ResultadoPagamento(false, codigoTransacao, motivo);
    }
}
