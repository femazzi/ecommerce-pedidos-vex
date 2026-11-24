package com.vex.ecommerce.modelo;

import com.vex.ecommerce.modelo.pagamento.ProcessadorPagamento;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Pedido {

    private String numero;
    private Cliente cliente;
    private LocalDateTime data;
    private final List<ItemPedido> itens = new ArrayList<>();
    private ProcessadorPagamento formaPagamento;

    public Pedido(String numero, Cliente cliente) {
        setNumero(numero);
        setCliente(cliente);
        this.data = LocalDateTime.now();
    }

    private void setNumero(String numero) {
        if (numero == null || numero.isBlank()) {
            throw new IllegalArgumentException("Número do pedido é obrigatório");
        }
        this.numero = numero.trim();
    }

    private void setCliente(Cliente cliente) {
        if (cliente == null) {
            throw new IllegalArgumentException("Cliente do pedido é obrigatório");
        }
        this.cliente = cliente;
    }

    // Métodos de negócio
    public void adicionarItem(Produto produto, int quantidade) {
        exigirPedidoEmAberto();
        ItemPedido item = new ItemPedido(produto, quantidade);
        if (!produto.temEstoqueDisponivel(quantidade)) {
            throw new IllegalStateException("Produto indisponível para a quantidade solicitada: "
                    + produto.getNome() + ". Estoque atual: " + produto.getQuantidadeEmEstoque());
        }
        produto.baixarEstoque(quantidade);
        itens.add(item);
    }

    public void adicionarItem(Produto produto) {
        adicionarItem(produto, 1);
    }

    public boolean pagarCom(ProcessadorPagamento pagamento) {
        return pagar(pagamento);
    }

    public boolean pagar(ProcessadorPagamento pagamento) {
        exigirPedidoEmAberto();
        if (itens.isEmpty()) {
            throw new IllegalStateException("Pedido sem itens não pode ser pago");
        }
        if (pagamento == null) {
            throw new IllegalArgumentException("Forma de pagamento é obrigatória");
        }
        if (pagamento.getComprovante() != null) {
            throw new IllegalStateException("Esta forma de pagamento já foi efetivada");
        }
        if (!pagamento.processar(calcularValorTotal())) {
            return false;
        }
        formaPagamento = pagamento;
        return true;
    }

    private void exigirPedidoEmAberto() {
        if (formaPagamento != null) {
            throw new IllegalStateException("Pedido já foi pago");
        }
    }

    public BigDecimal calcularValorTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (ItemPedido item : itens) {
            total = total.add(item.calcularSubtotal());
        }
        return total;
    }

    // Getters
    public String getNumero() {
        return numero;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public LocalDateTime getData() {
        return data;
    }

    public List<ItemPedido> getItens() {
        return Collections.unmodifiableList(itens);
    }

    public ProcessadorPagamento getFormaPagamento() {
        return formaPagamento;
    }

    public SituacaoPedido getSituacao() {
        return formaPagamento == null ? SituacaoPedido.ABERTO : SituacaoPedido.PAGO;
    }

    @Override
    public String toString() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("=== PEDIDO Nº %s ===\n", numero));
        sb.append(String.format("Data: %s\n", data.format(fmt)));
        sb.append(String.format("Cliente: %s\n", cliente.getIdentificacao()));
        sb.append("Itens:\n");
        for (ItemPedido item : itens) {
            sb.append(" - ").append(item.toString()).append("\n");
        }
        sb.append(String.format("TOTAL: R$ %.2f", calcularValorTotal()));
        return sb.toString();
    }
}
