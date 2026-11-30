package com.vex.ecommerce.modelo.pagamento;

import java.math.BigDecimal;

public interface ProcessadorPagamento {
    /**
     * Retorna true ao efetivar o pagamento e false quando ele fica pendente ou é recusado.
     * Argumentos inválidos são rejeitados com exceção.
     */
    boolean processar(BigDecimal valor);

    /** Retorna o comprovante da efetivação ou null enquanto ela não ocorrer. */
    String getComprovante();

    String getDescricao();
}
