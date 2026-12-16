package br.com.dio.checkout.pagamento;

public enum MetodoPagamento {

    PIX("Pix"),
    CARTAO_DE_CREDITO("Cartão de crédito"),
    BOLETO("Boleto");

    private final String descricao;

    MetodoPagamento(String descricao) {
        this.descricao = descricao;
    }

    public String descricao() {
        return descricao;
    }
}
