//* Esta classe representa os produtos disponíveis no e-commerce. Ela contém informações sobre cada produto, como nome, descrição, preço e quantidade em estoque. A classe também pode incluir métodos para manipular os produtos, como adicionar novos produtos, atualizar informações existentes e remover produtos do catálogo.

package com.vex.ecommerce.modelo;

import com.vex.ecommerce.excecao.EstoqueInsuficienteException;
import com.vex.ecommerce.excecao.ConflitoDeEstadoException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "produtos")
public class Produto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, updatable = false)
    private String codigo;
    @Column(nullable = false)
    private String nome;
    @Column(nullable = false)
    private String descricao;
    @Column(nullable = false)
    private String categoria = "Sem categoria";
    @Column(nullable = false, columnDefinition = "numeric")
    private BigDecimal preco;
    @Column(name = "estoque", nullable = false)
    private int quantidadeEmEstoque;
    @Column(nullable = false)
    private boolean ativo;

    protected Produto() {
    }

    // Construtor
    public Produto(String codigo, String nome, BigDecimal preco, int quantidadeEmEstoque) {
        setCodigo(codigo);
        setNome(nome);
        setDescricao(null);
        setPreco(preco);
        setQuantidadeEmEstoque(quantidadeEmEstoque);
        this.ativo = true; // Todo produto nasce ativo por regra de negócio
    }

    private void setCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("Código do produto é obrigatório");
        }
        this.codigo = codigo.trim();
    }

    // Métodos de negócio
    public boolean temEstoqueDisponivel(int quantidadeDesejada) {
        if (quantidadeDesejada <= 0) {
            throw new IllegalArgumentException(
                    "Quantidade desejada deve ser positiva: " + quantidadeDesejada);
        }
        return ativo && quantidadeEmEstoque >= quantidadeDesejada;
    }

    public void baixarEstoque(int quantidade) throws EstoqueInsuficienteException {
        exigirEstoqueDisponivel(quantidade);
        this.quantidadeEmEstoque -= quantidade;
    }

    void exigirEstoqueDisponivel(int quantidade) throws EstoqueInsuficienteException {
        if (quantidade <= 0) {
            throw new IllegalArgumentException("Quantidade deve ser positiva: " + quantidade);
        }
        if (!ativo) {
            throw new ConflitoDeEstadoException("Produto inativo. Escolha outro produto.");
        }
        if (quantidade > quantidadeEmEstoque) {
            throw new EstoqueInsuficienteException(codigo, quantidade, quantidadeEmEstoque);
        }
    }

    // Getters e Setters (sem setter para o atributo 'codigo')
    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome do produto é obrigatório");
        }
        this.nome = nome.trim();
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao == null ? "" : descricao.trim();
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        if (categoria == null || categoria.isBlank() || categoria.strip().length() > 50) {
            throw new IllegalArgumentException("Informe uma categoria de até 50 caracteres.");
        }
        this.categoria = categoria.strip();
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public void setPreco(BigDecimal preco) {
        if (preco == null) {
            throw new IllegalArgumentException("Preço é obrigatório");
        }
        if (preco.signum() <= 0) {
            throw new IllegalArgumentException("O preço deve ser maior que zero. Informe um valor positivo.");
        }
        this.preco = preco;
    }

    public int getQuantidadeEmEstoque() {
        return quantidadeEmEstoque;
    }

    public void setQuantidadeEmEstoque(int quantidadeEmEstoque) {
        if (quantidadeEmEstoque < 0) {
            throw new IllegalArgumentException(
                    "Estoque não pode ser negativo: " + quantidadeEmEstoque);
        }
        this.quantidadeEmEstoque = quantidadeEmEstoque;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    @Override
    public String toString() {
        return String.format("[%s] %s - R$ %.2f (%d em estoque)", codigo, nome, preco, quantidadeEmEstoque);
    }
}
