package com.vex.ecommerce.excecao;

public class PedidoInvalidoException extends ECommerceException {
    private final String numeroPedido;

    public PedidoInvalidoException(String numeroPedido, String orientacao) {
        super("Pedido " + numeroPedido + ": " + orientacao);
        this.numeroPedido = numeroPedido;
    }

    public String getNumeroPedido() {
        return numeroPedido;
    }
}
