package com.vex.ecommerce.excecao;

public abstract class ECommerceException extends Exception {
    protected ECommerceException(String mensagem) {
        super(mensagem);
    }
}
