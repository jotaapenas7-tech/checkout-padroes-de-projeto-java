package br.com.dio.checkout.dominio;

public record Endereco(String logradouro, String numero, String cidade, String uf, String cep) {

    public Endereco {
        if (logradouro == null || logradouro.isBlank()) {
            throw new IllegalArgumentException("O logradouro é obrigatório");
        }
        if (cidade == null || cidade.isBlank()) {
            throw new IllegalArgumentException("A cidade é obrigatória");
        }
        if (uf == null || !uf.trim().matches("[A-Za-z]{2}")) {
            throw new IllegalArgumentException("UF inválida: " + uf);
        }
        String somenteDigitos = cep == null ? "" : cep.replaceAll("\\D", "");
        if (somenteDigitos.length() != 8) {
            throw new IllegalArgumentException("CEP inválido: " + cep);
        }
        numero = (numero == null || numero.isBlank()) ? "s/n" : numero.trim();
        uf = uf.trim().toUpperCase();
        cep = somenteDigitos;
    }

    @Override
    public String toString() {
        return "%s, %s - %s/%s (CEP %s-%s)".formatted(
                logradouro, numero, cidade, uf, cep.substring(0, 5), cep.substring(5));
    }
}
