package com.vex.ecommerce.excecao;

import java.math.BigDecimal;

public class PagamentoRecusadoException extends ECommerceException {
    private final String numeroPedido;
    private final String formaPagamento;
    private final BigDecimal valor;

    public PagamentoRecusadoException(String numeroPedido, String formaPagamento, BigDecimal valor) {
        super("Pagamento do pedido " + numeroPedido + " não aprovado (" + formaPagamento
                + "). Verifique a forma de pagamento, aguarde a confirmação ou tente outra.");
        this.numeroPedido = numeroPedido;
        this.formaPagamento = formaPagamento;
        this.valor = valor;
    }

    public String getNumeroPedido() {
        return numeroPedido;
    }

    public String getFormaPagamento() {
        return formaPagamento;
    }

    public BigDecimal getValor() {
        return valor;
    }
}
