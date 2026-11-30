package com.vex.ecommerce.modelo.pagamento;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PixTest {

    private final Pix pix = new Pix(BigDecimal.TEN, " pix@example.com ", TipoChavePix.EMAIL);

    @Test
    @DisplayName("Normaliza a chave e preserva o tipo informado")
    void normalizaChave() {
        assertEquals("pix@example.com", pix.getChave());
        assertEquals(TipoChavePix.EMAIL, pix.getTipoDaChave());
    }

    @Test
    @DisplayName("Aprova Pix com o mesmo valor em escala decimal diferente")
    void aprovaValorEquivalente() {
        assertTrue(pix.processar(new BigDecimal("10.00")));
        assertNotNull(pix.getComprovante());
        assertNotNull(pix.getDataDoPagamento());
    }

    @Test
    @DisplayName("Preserva comprovante e data em nova consulta")
    void preservaPrimeiraEfetivacao() {
        pix.processar();
        String comprovante = pix.getComprovante();
        var data = pix.getDataDoPagamento();

        assertTrue(pix.processar());
        assertEquals(comprovante, pix.getComprovante());
        assertEquals(data, pix.getDataDoPagamento());
        assertThrows(IllegalStateException.class, () -> pix.setValor(BigDecimal.ONE));
    }

    @Test
    @DisplayName("Recusa chave incompatível, tipo ausente ou valor nulo")
    void rejeitaChaveOuValorInvalidos() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> new Pix(BigDecimal.TEN, " ", TipoChavePix.EMAIL)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new Pix(BigDecimal.TEN, "123", TipoChavePix.EMAIL)),
                () -> assertThrows(IllegalArgumentException.class, () -> new Pix(BigDecimal.TEN, "123", null)),
                () -> assertThrows(IllegalArgumentException.class, () -> new Pix(null, "123", TipoChavePix.CPF)));
    }
}
