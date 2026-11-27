package com.vex.ecommerce.modelo;

import com.vex.ecommerce.excecao.EstoqueInsuficienteException;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProdutoTest {

    private final Produto produto = new Produto(" P-01 ", " Teclado ", new BigDecimal("49.90"), 5);

    @Test
    @DisplayName("Normaliza a identificação e inicializa o produto ativo")
    void criaProdutoAtivo() {
        assertAll(
                () -> assertEquals("P-01", produto.getCodigo()),
                () -> assertEquals("Teclado", produto.getNome()),
                () -> assertTrue(produto.isAtivo()),
                () -> assertEquals("", produto.getDescricao()));
    }

    @Test
    @DisplayName("Atualiza preço e descrição")
    void atualizaDados() {
        produto.setPreco(new BigDecimal("45.50"));
        produto.setDescricao(" USB ");
        assertEquals(0, new BigDecimal("45.50").compareTo(produto.getPreco()));
        assertEquals("USB", produto.getDescricao());
    }

    @Test
    @DisplayName("Baixa todo o estoque disponível")
    void baixaEstoque() throws Exception {
        assertTrue(produto.temEstoqueDisponivel(5));
        produto.baixarEstoque(5);
        assertEquals(0, produto.getQuantidadeEmEstoque());
        assertFalse(produto.temEstoqueDisponivel(1));
    }

    @Test
    @DisplayName("Recusa nome vazio, preço inválido e estoque negativo")
    void recusaCadastroInvalido() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new Produto("P", " ", BigDecimal.ONE, 1)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new Produto("P", "Teclado", null, 1)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new Produto("P", "Teclado", BigDecimal.ZERO, 1)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new Produto("P", "Teclado", BigDecimal.ONE.negate(), 1)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new Produto("P", "Teclado", BigDecimal.ONE, -1)));
    }

    @Test
    @DisplayName("Informa o estoque disponível e preserva a quantidade")
    void preservaEstoqueInsuficiente() {
        EstoqueInsuficienteException erro =
                assertThrows(EstoqueInsuficienteException.class, () -> produto.baixarEstoque(6));
        assertAll(
                () -> assertEquals("P-01", erro.getCodigoProduto()),
                () -> assertEquals(6, erro.getQuantidadeSolicitada()),
                () -> assertEquals(5, erro.getQuantidadeDisponivel()),
                () -> assertEquals(5, produto.getQuantidadeEmEstoque()));
    }

    @Test
    @DisplayName("Bloqueia baixa inválida ou em produto inativo")
    void impedeBaixaInvalida() {
        assertThrows(IllegalArgumentException.class, () -> produto.baixarEstoque(0));
        produto.setAtivo(false);
        assertFalse(produto.temEstoqueDisponivel(1));
        assertThrows(IllegalStateException.class, () -> produto.baixarEstoque(1));
        assertEquals(5, produto.getQuantidadeEmEstoque());
    }
}
