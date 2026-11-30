package com.vex.ecommerce.modelo.pagamento;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoletoTest {

    private final LocalDate vencimento = LocalDate.now().plusDays(2);
    private final Boleto boleto = new Boleto(BigDecimal.TEN, " 123 ", vencimento);

    @Test
    @DisplayName("Normaliza código de barras e mantém o vencimento")
    void preservaCodigoEVencimento() {
        assertEquals("123", boleto.getCodigoDeBarras());
        assertEquals(vencimento, boleto.getDataDeVencimento());
    }

    @Test
    @DisplayName("Efetiva e emite comprovante depois da compensação")
    void processaDepoisDeCompensar() {
        boleto.compensar();
        assertTrue(boleto.processar(BigDecimal.TEN));
        assertNotNull(boleto.getComprovante());
    }

    @Test
    @DisplayName("Inclui vencimento no resumo do boleto")
    void incluiVencimentoNoResumo() {
        assertTrue(boleto.getResumo().contains(vencimento.toString()));
    }

    @Test
    @DisplayName("Mantém boleto sem data e comprovante antes da compensação")
    void mantemPendente() {
        assertFalse(boleto.processar(BigDecimal.TEN));
        assertNull(boleto.getComprovante());
        assertNull(boleto.getDataDoPagamento());
    }

    @Test
    @DisplayName("Recusa boleto com vencimento passado")
    void recusaVencimentoPassado() {
        assertThrows(IllegalArgumentException.class,
                () -> new Boleto(BigDecimal.TEN, "123", LocalDate.now().minusDays(1)));
    }
}
