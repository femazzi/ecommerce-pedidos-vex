package com.vex.ecommerce.modelo.pagamento;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CartaoCreditoTest {

    @Test
    @DisplayName("Aprova cartão em uma parcela")
    void aprovaAVista() {
        CartaoCredito cartao = new CartaoCredito(BigDecimal.TEN, "**** 1000", "Visa", 1);
        assertTrue(cartao.processar(BigDecimal.TEN));
        assertNotNull(cartao.getComprovante());
    }

    @Test
    @DisplayName("Aceita o máximo de doze parcelas")
    void permiteDozeParcelas() {
        CartaoCredito cartao = new CartaoCredito(BigDecimal.TEN, "**** 1000", "Visa", 12);
        assertEquals(12, cartao.getQuantidadeDeParcelas());
        assertTrue(cartao.getResumo().contains("12x"));
    }

    @Test
    @DisplayName("Aprova compra no valor exato do limite")
    void aprovaNoLimite() {
        CartaoCredito cartao = new CartaoCredito(BigDecimal.TEN, "**** 1000", "Visa", 2, BigDecimal.TEN);
        assertTrue(cartao.processar(BigDecimal.TEN));
        assertEquals("Cartão de crédito Visa", cartao.getDescricao());
    }

    @Test
    @DisplayName("Recusa valor acima do limite e mantém comprovante ausente")
    void recusaAcimaDoLimite() {
        CartaoCredito cartao = new CartaoCredito(BigDecimal.TEN, "**** 1000", "Visa", 1, new BigDecimal("9.99"));
        assertFalse(cartao.processar(BigDecimal.TEN));
        assertNull(cartao.getComprovante());
    }

    @Test
    @DisplayName("Recusa parcelamento fora da faixa aceita")
    void validaParcelas() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new CartaoCredito(BigDecimal.TEN, "**** 1000", "Visa", 0)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new CartaoCredito(BigDecimal.TEN, "**** 1000", "Visa", 13)));
    }
}
