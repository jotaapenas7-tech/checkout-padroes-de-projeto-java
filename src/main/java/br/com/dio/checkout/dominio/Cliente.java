package br.com.dio.checkout.dominio;

public record Cliente(String nome, String email) {

    public Cliente {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome do cliente é obrigatório");
        }
        if (email == null || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("E-mail do cliente inválido: " + email);
        }
    }

    public String primeiroNome() {
        return nome.trim().split("\\s+")[0];
    }
}
