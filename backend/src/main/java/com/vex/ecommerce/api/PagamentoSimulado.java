package com.vex.ecommerce.api;

import com.vex.ecommerce.modelo.pagamento.ProcessadorPagamento;

import java.math.BigDecimal;
import java.util.UUID;

final class PagamentoSimulado implements ProcessadorPagamento {
    enum Metodo { PIX, CARTAO_CREDITO, BOLETO, VALE_COMPRAS }
    enum Resultado { APROVADO, RECUSADO }

    private final Metodo metodo;
    private final Resultado resultado;
    private String comprovante;

    PagamentoSimulado(Metodo metodo, Resultado resultado) {
        this.metodo = metodo;
        this.resultado = resultado;
    }

    @Override
    public boolean processar(BigDecimal valor) {
        if (resultado == Resultado.RECUSADO) {
            return false;
        }
        comprovante = UUID.randomUUID().toString();
        return true;
    }

    @Override
    public String getComprovante() {
        return comprovante;
    }

    @Override
    public String getDescricao() {
        return metodo.name();
    }
}
