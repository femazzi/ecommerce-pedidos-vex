package com.vex.ecommerce.util;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PedidoUtilsTest {

    @Test
    @DisplayName("Gera número de pedido no formato da equipe")
    void geraNumero() {
        assertTrue(PedidoUtils.gerarNumeroDoPedido().matches("PED-[0-9]{4}-[0-9]{5}"));
    }

    @Test
    @DisplayName("Soma os subtotais com precisão decimal")
    void somaPrecos() {
        BigDecimal total = PedidoUtils.calcularSubtotal(
                new BigDecimal[] {new BigDecimal("0.10"), new BigDecimal("0.20")}, new int[] {3, 1});
        assertEquals(0, new BigDecimal("0.50").compareTo(total));
    }

    @Test
    @DisplayName("Aplica frete mínimo, quilo iniciado e limiar de frete grátis")
    void aplicaFaixasDeFrete() {
        assertAll(
                () -> assertEquals(0, new BigDecimal("12.00").compareTo(
                        PedidoUtils.calcularFrete(1, new BigDecimal("299.99")))),
                () -> assertEquals(0, new BigDecimal("15.00").compareTo(
                        PedidoUtils.calcularFrete(1.01, new BigDecimal("299.99")))),
                () -> assertEquals(0, PedidoUtils.calcularFrete(2, new BigDecimal("300.00")).signum()));
    }

    @Test
    @DisplayName("Aplica desconto de dez por cento até cem reais")
    void limitaDesconto() {
        assertAll(
                () -> assertEquals(0, new BigDecimal("25.00").compareTo(
                        PedidoUtils.calcularDesconto(new BigDecimal("250.00")))),
                () -> assertEquals(0, new BigDecimal("100.00").compareTo(
                        PedidoUtils.calcularDesconto(new BigDecimal("1200.00")))));
    }
}
