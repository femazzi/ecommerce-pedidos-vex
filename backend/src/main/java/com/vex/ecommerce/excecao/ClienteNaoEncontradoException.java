package com.vex.ecommerce.excecao;

public class ClienteNaoEncontradoException extends ECommerceException {
    private final String cpf;

    public ClienteNaoEncontradoException(String cpf) {
        super("Cliente não encontrado. Confira o CPF ou cadastre o cliente antes de continuar.");
        this.cpf = cpf;
    }

    public String getCpf() {
        return cpf;
    }
}
