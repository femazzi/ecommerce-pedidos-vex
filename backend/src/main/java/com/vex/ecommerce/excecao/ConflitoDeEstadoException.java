package com.vex.ecommerce.excecao;

public class ConflitoDeEstadoException extends IllegalStateException {
    public ConflitoDeEstadoException(String mensagem) {
        super(mensagem);
    }

    public ConflitoDeEstadoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
