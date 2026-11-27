package com.vex.ecommerce.modelo;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ItemPedidoTest {

    private final Produto produto = new Produto("P-01", "Teclado", new BigDecimal("10.50"), 3);

    @Test
    @DisplayName("Mantém o produto e a quantidade informados")
    void mantemVinculo() {
        ItemPedido item = new ItemPedido(produto, 2);
        assertSame(produto, item.getProduto());
        assertEquals(2, item.getQuantidade());
    }

    @Test
    @DisplayName("Multiplica preço decimal pela quantidade")
    void calculaSubtotalExato() {
        ItemPedido item = new ItemPedido(produto, 3);
        assertEquals(0, new BigDecimal("31.50").compareTo(item.calcularSubtotal()));
    }

    @Test
    @DisplayName("Mantém o preço praticado após mudança no catálogo")
    void congelaPrecoPraticado() {
        ItemPedido item = new ItemPedido(produto, 2);
        produto.setPreco(new BigDecimal("12.00"));
        assertEquals(0, new BigDecimal("10.50").compareTo(item.getPrecoPraticado()));
        assertEquals(0, new BigDecimal("21.00").compareTo(item.calcularSubtotal()));
    }

    @Test
    @DisplayName("Recusa produto ausente ou quantidade não positiva")
    void rejeitaItemInvalido() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> new ItemPedido(null, 1)),
                () -> assertThrows(IllegalArgumentException.class, () -> new ItemPedido(produto, 0)),
                () -> assertThrows(IllegalArgumentException.class, () -> new ItemPedido(produto, -1)));
    }
}
