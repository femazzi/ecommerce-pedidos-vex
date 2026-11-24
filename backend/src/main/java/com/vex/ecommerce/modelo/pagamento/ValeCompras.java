package com.vex.ecommerce.modelo.pagamento;

import java.math.BigDecimal;

public class ValeCompras extends FormaPagamento {
    private BigDecimal saldo;

    public ValeCompras(BigDecimal valor, BigDecimal saldo) {
        super(valor);
        if (saldo == null || saldo.signum() < 0) {
            throw new IllegalArgumentException("Saldo do vale-compras deve ser informado e não pode ser negativo");
        }
        this.saldo = saldo;
    }

    public BigDecimal getSaldo() {
        return saldo;
    }

    @Override
    public boolean processar() {
        if (getComprovante() != null) {
            return true;
        }
        if (saldo.compareTo(getValor()) < 0) {
            return false;
        }
        saldo = saldo.subtract(getValor());
        registrarPagamento();
        return true;
    }

    @Override
    public String getDescricao() {
        return "Vale-compras";
    }
}
