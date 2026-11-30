package com.vex.ecommerce.modelo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClienteTest {

    private final Cliente cliente =
            new Cliente(" Ana ", "529.982.247-25", "ana@example.com", "11999999999", "Rua A");

    @Test
    @DisplayName("Identifica o cliente por nome e CPF")
    void identificaCliente() {
        assertEquals("Ana (CPF: 529.982.247-25)", cliente.getIdentificacao());
    }

    @Test
    @DisplayName("Normaliza um CPF válido para consulta")
    void normalizaCpf() {
        assertEquals("52998224725", Cliente.normalizarCpf(cliente.getCpf()));
    }

    @Test
    @DisplayName("Atualiza o contato e inclui o e-mail no resumo")
    void atualizaContato() {
        cliente.setEmail(" vendas@example.com ");
        cliente.setTelefone(" 11988888888 ");
        cliente.setEndereco(" Rua B ");
        assertAll(
                () -> assertTrue(cliente.getResumo().endsWith("vendas@example.com")),
                () -> assertEquals("11988888888", cliente.getTelefone()),
                () -> assertEquals("Rua B", cliente.getEndereco()));
    }

    @Test
    @DisplayName("Recusa nome vazio, CPF inválido e e-mail malformado")
    void rejeitaDadosInvalidos() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> cliente.setNome(" ")),
                () -> assertThrows(IllegalArgumentException.class, () -> Cliente.normalizarCpf("123")),
                () -> assertThrows(IllegalArgumentException.class, () -> Cliente.normalizarCpf("11111111111")),
                () -> assertThrows(IllegalArgumentException.class, () -> Cliente.normalizarCpf("52998224726")),
                () -> assertThrows(IllegalArgumentException.class, () -> cliente.setEmail("ana@exemplo")),
                () -> assertEquals("ana@example.com", cliente.getEmail()));
    }
}
