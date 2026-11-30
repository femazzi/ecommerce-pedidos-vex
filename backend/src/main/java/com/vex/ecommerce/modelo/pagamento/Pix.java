package com.vex.ecommerce.modelo.pagamento;

import java.math.BigDecimal;

public class Pix extends FormaPagamento {

    private final String chave;
    private final TipoChavePix tipoDaChave;

    public Pix(BigDecimal valor, String chave, TipoChavePix tipoDaChave) {
        super(valor);
        if (tipoDaChave == null) {
            throw new IllegalArgumentException("Tipo da chave Pix é obrigatório");
        }
        if (chave == null || chave.isBlank()) {
            throw new IllegalArgumentException("Chave Pix é obrigatória");
        }
        String chaveNormalizada = chave.strip();
        if (!tipoDaChave.aceita(chaveNormalizada)) {
            throw new IllegalArgumentException("Formato de chave Pix incompatível com o tipo " + tipoDaChave);
        }
        this.chave = chaveNormalizada;
        this.tipoDaChave = tipoDaChave;
    }

    public String getChave() {
        return chave;
    }

    public TipoChavePix getTipoDaChave() {
        return tipoDaChave;
    }

    @Override
    public boolean processar() {
        registrarPagamento();
        return true;
    }

    @Override
    public String getResumo() {
        return super.getResumo() + " (chave " + chave + ")";
    }
}
