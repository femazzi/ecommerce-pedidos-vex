package com.vex.ecommerce.modelo.pagamento;

import java.util.regex.Pattern;

public enum TipoChavePix {
    CPF("[0-9]{11}"),
    CNPJ("[0-9]{14}"),
    EMAIL("[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+"),
    TELEFONE("\\+[1-9][0-9]{7,14}"),
    ALEATORIA("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}");

    private final Pattern formato;

    TipoChavePix(String formato) {
        this.formato = Pattern.compile(formato, Pattern.CASE_INSENSITIVE);
    }

    boolean aceita(String chave) {
        return formato.matcher(chave).matches();
    }
}
