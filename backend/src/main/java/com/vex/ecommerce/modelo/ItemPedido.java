package com.vex.ecommerce.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "itens_pedido")
public class ItemPedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_id", nullable = false, updatable = false)
    private Pedido pedido;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id", nullable = false, updatable = false)
    private Produto produto;
    @Column(nullable = false)
    private int quantidade;
    @Column(nullable = false, updatable = false, columnDefinition = "numeric")
    private BigDecimal precoPraticado; // Registra o preço no momento da compra

    protected ItemPedido() {
    }

    ItemPedido(Produto produto, int quantidade) {
        setProduto(produto);
        setQuantidade(quantidade);
        setPrecoPraticado(produto.getPreco()); // Congela o preço atual do produto
    }

    void vincularAoPedido(Pedido pedido) {
        this.pedido = pedido;
    }

    public Long getId() {
        return id;
    }

    private void setProduto(Produto produto) {
        if (produto == null) {
            throw new IllegalArgumentException("Produto do item é obrigatório");
        }
        this.produto = produto;
    }

    private void setPrecoPraticado(BigDecimal precoPraticado) {
        if (precoPraticado == null) {
            throw new IllegalArgumentException("Preço praticado é obrigatório");
        }
        if (precoPraticado.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Preço praticado não pode ser negativo: " + precoPraticado);
        }
        this.precoPraticado = precoPraticado;
    }

    // Método de negócio
    public BigDecimal calcularSubtotal() {
        return precoPraticado.multiply(BigDecimal.valueOf(quantidade));
    }

    public Produto getProduto() {
        return produto;
    }

    public int getQuantidade() {
        return quantidade;
    }

    private void setQuantidade(int quantidade) {
        if (quantidade <= 0) {
            throw new IllegalArgumentException("Quantidade do item deve ser positiva: " + quantidade);
        }
        this.quantidade = quantidade;
    }

    public BigDecimal getPrecoPraticado() {
        return precoPraticado;
    }

    @Override
    public String toString() {
        return String.format("%s x%d (R$ %.2f un.) -> Subtotal: R$ %.2f",
                produto.getNome(), quantidade, precoPraticado, calcularSubtotal());
    }
}
