package com.vex.ecommerce.excecao;

public class CadastroDuplicadoException extends ECommerceException {
    private final String entidade;
    private final String campo;

    public CadastroDuplicadoException(String entidade, String campo) {
        super("Já existe um cadastro de " + entidade + " com esse " + campo
                + ". Use o cadastro existente ou confira o identificador informado.");
        this.entidade = entidade;
        this.campo = campo;
    }

    public String getEntidade() {
        return entidade;
    }

    public String getCampo() {
        return campo;
    }
}
