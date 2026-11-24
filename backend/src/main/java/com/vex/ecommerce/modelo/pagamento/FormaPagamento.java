package com.vex.ecommerce.modelo.pagamento;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public abstract class FormaPagamento implements ProcessadorPagamento {

    private BigDecimal valor;
    private LocalDateTime dataDoPagamento;
    private String comprovante;

    protected FormaPagamento(BigDecimal valor) {
        setValor(valor);
    }

    public BigDecimal getValor() {
        return valor;
    }

    public void setValor(BigDecimal valor) {
        if (dataDoPagamento != null) {
            throw new IllegalStateException("O valor de um pagamento efetivado não pode ser alterado");
        }
        if (valor == null || valor.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Valor do pagamento deve ser positivo: " + valor);
        }
        this.valor = valor;
    }

    /**
     * Retorna a data da primeira efetivação, ou null enquanto o pagamento não for efetivado.
     */
    public LocalDateTime getDataDoPagamento() {
        return dataDoPagamento;
    }

    protected final void registrarPagamento() {
        if (dataDoPagamento == null) {
            dataDoPagamento = LocalDateTime.now();
            comprovante = getDescricao() + " - " + UUID.randomUUID();
        }
    }

    @Override
    public final boolean processar(BigDecimal valor) {
        if (valor == null || getValor().compareTo(valor) != 0) {
            throw new IllegalArgumentException("O valor do pagamento deve ser igual ao total do pedido");
        }
        return comprovante != null || processar();
    }

    @Override
    public final String getComprovante() {
        return comprovante;
    }

    @Override
    public String getDescricao() {
        return getClass().getSimpleName();
    }

    public abstract boolean processar();

    public String getResumo() {
        return String.format("%s no valor de R$ %.2f", getClass().getSimpleName(), valor);
    }
}
