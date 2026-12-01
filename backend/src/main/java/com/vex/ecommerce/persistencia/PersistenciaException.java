package com.vex.ecommerce.persistencia;

import java.sql.SQLException;

public class PersistenciaException extends RuntimeException {
    public PersistenciaException(String mensagem) {
        super(mensagem);
    }

    public PersistenciaException(String mensagem, SQLException causa) {
        super(mensagem, causa);
    }

    static void validarId(long id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Informe um ID positivo: " + id);
        }
    }

    static void exigirAlteracao(int linhas, String mensagem) {
        if (linhas == 0) {
            throw new PersistenciaException(mensagem);
        }
    }

    static PersistenciaException traduzirReferencia(SQLException causa, String mensagem, String mensagemReferencia) {
        return new PersistenciaException("23503".equals(causa.getSQLState()) ? mensagemReferencia : mensagem, causa);
    }
}
