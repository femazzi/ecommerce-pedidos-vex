package com.vex.ecommerce.modelo.pagamento;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValeComprasTest {

    @Test
    @DisplayName("Debita o valor aprovado do saldo do vale")
    void debitaValor() {
        ValeCompras vale = new ValeCompras(BigDecimal.TEN, new BigDecimal("25"));
        assertTrue(vale.processar(BigDecimal.TEN));
        assertEquals(0, new BigDecimal("15").compareTo(vale.getSaldo()));
    }

    @Test
    @DisplayName("Permite uso do saldo total")
    void usaTodoSaldo() {
        ValeCompras vale = new ValeCompras(BigDecimal.TEN, BigDecimal.TEN);
        assertTrue(vale.processar(BigDecimal.TEN));
        assertEquals(0, vale.getSaldo().signum());
    }

    @Test
    @DisplayName("Preserva saldo e comprovante em repetição do processamento")
    void naoDuplicaDebito() {
        ValeCompras vale = new ValeCompras(BigDecimal.TEN, new BigDecimal("25"));
        assertTrue(vale.processar());
        String comprovante = vale.getComprovante();

        assertTrue(vale.processar());
        assertEquals(comprovante, vale.getComprovante());
        assertEquals(0, new BigDecimal("15").compareTo(vale.getSaldo()));
    }

    @Test
    @DisplayName("Recusa valor maior que o saldo sem débito")
    void recusaSemSaldo() {
        ValeCompras vale = new ValeCompras(BigDecimal.TEN, BigDecimal.ONE);
        assertFalse(vale.processar(BigDecimal.TEN));
        assertEquals(0, BigDecimal.ONE.compareTo(vale.getSaldo()));
        assertNull(vale.getComprovante());
    }

    @Test
    @DisplayName("Recusa saldo inicial negativo")
    void rejeitaSaldoNegativo() {
        assertThrows(IllegalArgumentException.class, () -> new ValeCompras(BigDecimal.TEN, BigDecimal.ONE.negate()));
    }
}
