package br.com.dio.checkout.dominio;

public enum TipoEnvio {

    ECONOMICO("Econômico", true),
    EXPRESSO("Expresso", true),
    RETIRADA_NA_LOJA("Retirada na loja", false);

    private final String descricao;
    private final boolean exigeEndereco;

    TipoEnvio(String descricao, boolean exigeEndereco) {
        this.descricao = descricao;
        this.exigeEndereco = exigeEndereco;
    }

    public String descricao() {
        return descricao;
    }

    public boolean exigeEndereco() {
        return exigeEndereco;
    }
}
