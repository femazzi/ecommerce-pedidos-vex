package com.vex.ecommerce.modelo;

import com.vex.ecommerce.excecao.EstoqueInsuficienteException;
import com.vex.ecommerce.excecao.PagamentoRecusadoException;
import com.vex.ecommerce.excecao.PedidoInvalidoException;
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
    public void adicionarItem(Produto produto, int quantidade)
            throws EstoqueInsuficienteException, PedidoInvalidoException {
        exigirPedidoEmAberto();
        ItemPedido item = new ItemPedido(produto, quantidade);
        produto.baixarEstoque(quantidade);
        itens.add(item);
    }

    public void adicionarItem(Produto produto) throws EstoqueInsuficienteException, PedidoInvalidoException {
        adicionarItem(produto, 1);
    }

    public boolean pagarCom(ProcessadorPagamento pagamento)
            throws PedidoInvalidoException, PagamentoRecusadoException {
        return pagar(pagamento);
    }

    public boolean pagar(ProcessadorPagamento pagamento) throws PedidoInvalidoException, PagamentoRecusadoException {
        exigirPedidoEmAberto();
        if (itens.isEmpty()) {
            throw new PedidoInvalidoException(numero, "Adicione ao menos um item antes de pagar.");
        }
        if (pagamento == null) {
            throw new IllegalArgumentException("Escolha uma forma de pagamento antes de continuar.");
        }
        if (pagamento.getComprovante() != null) {
            throw new PedidoInvalidoException(numero, "Escolha uma nova forma de pagamento; a anterior já foi efetivada.");
        }
        BigDecimal total = calcularValorTotal();
        if (!pagamento.processar(total)) {
            throw new PagamentoRecusadoException(numero, pagamento.getDescricao(), total);
        }
        formaPagamento = pagamento;
        return true;
    }

    private void exigirPedidoEmAberto() throws PedidoInvalidoException {
        if (formaPagamento != null) {
            throw new PedidoInvalidoException(numero, "Este pedido já foi pago. Consulte o comprovante ou abra outro pedido.");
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
