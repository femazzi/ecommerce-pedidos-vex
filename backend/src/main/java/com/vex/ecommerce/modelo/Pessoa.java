package com.vex.ecommerce.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

@MappedSuperclass
public abstract class Pessoa {

    @Column(nullable = false)
    private String nome;
    private String documento;

    protected Pessoa() {
    }

    protected Pessoa(String nome, String documento) {
        setNome(nome);
        setDocumento(documento);
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome é obrigatório");
        }
        this.nome = nome.trim();
    }

    public String getDocumento() {
        return documento;
    }

    private void setDocumento(String documento) {
        if (documento == null || documento.isBlank()) {
            throw new IllegalArgumentException("Documento é obrigatório");
        }
        this.documento = documento.trim();
    }

    public String getResumo() {
        return nome + " (" + documento + ")";
    }

    public abstract String getIdentificacao();
}
