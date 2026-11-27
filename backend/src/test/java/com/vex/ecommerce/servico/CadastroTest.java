package com.vex.ecommerce.servico;

import com.vex.ecommerce.excecao.CadastroDuplicadoException;
import com.vex.ecommerce.excecao.ClienteNaoEncontradoException;
import com.vex.ecommerce.modelo.Cliente;
import com.vex.ecommerce.modelo.Produto;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CadastroTest {

    private final Cadastro cadastro = new Cadastro();
    private final Cliente cliente =
            new Cliente("Ana", "529.982.247-25", "ana@example.com", "11999999999", "Rua A");

    @Test
    @DisplayName("Aceita produtos com códigos distintos")
    void cadastraProduto() throws Exception {
        cadastro.cadastrarProduto(new Produto("P-01", "Teclado", BigDecimal.ONE, 3));
        cadastro.cadastrarProduto(new Produto("P-02", "Mouse", BigDecimal.ONE, 2));
    }

    @Test
    @DisplayName("Encontra o cliente usando apenas os dígitos do CPF")
    void buscaPorCpfSemMascara() throws Exception {
        cadastro.cadastrarCliente(cliente);
        assertSame(cliente, cadastro.buscarCliente("52998224725"));
    }

    @Test
    @DisplayName("Encontra o cliente usando CPF com máscara")
    void buscaPorCpfComMascara() throws Exception {
        cadastro.cadastrarCliente(cliente);
        assertSame(cliente, cadastro.buscarCliente("529.982.247-25"));
    }

    @Test
    @DisplayName("Bloqueia CPF duplicado e preserva o cadastro original")
    void rejeitaCpfDuplicado() throws Exception {
        cadastro.cadastrarCliente(cliente);
        Cliente duplicado = new Cliente("Outra", "52998224725", "outra@example.com", "11", "Rua B");
        CadastroDuplicadoException erro =
                assertThrows(CadastroDuplicadoException.class, () -> cadastro.cadastrarCliente(duplicado));
        assertAll(
                () -> assertEquals("CPF", erro.getCampo()),
                () -> assertEquals("cliente", erro.getEntidade()),
                () -> assertSame(cliente, cadastro.buscarCliente("52998224725")));
    }

    @Test
    @DisplayName("Bloqueia o cadastro de código de produto repetido")
    void rejeitaCodigoDuplicado() throws Exception {
        cadastro.cadastrarProduto(new Produto("P-01", "Teclado", BigDecimal.ONE, 3));
        Produto duplicado = new Produto("P-01", "Mouse", BigDecimal.ONE, 2);
        CadastroDuplicadoException erro =
                assertThrows(CadastroDuplicadoException.class, () -> cadastro.cadastrarProduto(duplicado));
        assertEquals("código", erro.getCampo());
    }

    @Test
    @DisplayName("Informa o CPF normalizado quando não há cadastro")
    void sinalizaClienteAusente() {
        ClienteNaoEncontradoException erro = assertThrows(
                ClienteNaoEncontradoException.class, () -> cadastro.buscarCliente("529.982.247-25"));
        assertEquals("52998224725", erro.getCpf());
    }
}
