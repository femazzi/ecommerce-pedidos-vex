package com.vex.ecommerce.modelo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FuncionarioTest {

    private final Funcionario funcionario = new Funcionario("Bia", "123", " F-01 ", "Analista");

    @Test
    @DisplayName("Usa matrícula na identificação")
    void identificaPorMatricula() {
        assertEquals("Bia - matrícula F-01", funcionario.getIdentificacao());
    }

    @Test
    @DisplayName("Complementa o resumo da pessoa com o cargo")
    void resumeComDocumentoECargo() {
        assertEquals("Bia (123) - Analista", funcionario.getResumo());
    }

    @Test
    @DisplayName("Atualiza o cargo")
    void mudaCargo() {
        funcionario.setCargo(" Supervisora ");
        assertEquals("Supervisora", funcionario.getCargo());
    }

    @Test
    @DisplayName("Exige documento, matrícula e cargo")
    void validaCamposObrigatorios() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new Funcionario("Bia", "", "F-01", "Analista")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new Funcionario("Bia", "123", " ", "Analista")),
                () -> assertThrows(IllegalArgumentException.class, () -> funcionario.setCargo(null)));
    }
}
