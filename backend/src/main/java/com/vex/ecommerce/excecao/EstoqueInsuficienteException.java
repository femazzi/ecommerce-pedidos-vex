package com.vex.ecommerce.excecao;

public class EstoqueInsuficienteException extends ECommerceException {
    private final String codigoProduto;
    private final int quantidadeSolicitada;
    private final int quantidadeDisponivel;

    public EstoqueInsuficienteException(String codigoProduto, int quantidadeSolicitada, int quantidadeDisponivel) {
        super("Estoque insuficiente para o produto " + codigoProduto + ". Disponível: " + quantidadeDisponivel
                + ". Reduza a quantidade solicitada ou escolha outro produto.");
        this.codigoProduto = codigoProduto;
        this.quantidadeSolicitada = quantidadeSolicitada;
        this.quantidadeDisponivel = quantidadeDisponivel;
    }

    public String getCodigoProduto() {
        return codigoProduto;
    }

    public int getQuantidadeSolicitada() {
        return quantidadeSolicitada;
    }

    public int getQuantidadeDisponivel() {
        return quantidadeDisponivel;
    }
}
