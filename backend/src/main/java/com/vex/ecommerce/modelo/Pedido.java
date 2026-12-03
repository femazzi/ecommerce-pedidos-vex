package com.vex.ecommerce.modelo;

import com.vex.ecommerce.excecao.EstoqueInsuficienteException;
import com.vex.ecommerce.excecao.PagamentoRecusadoException;
import com.vex.ecommerce.excecao.PedidoInvalidoException;
import com.vex.ecommerce.modelo.pagamento.ProcessadorPagamento;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

@Entity
@Table(name = "pedidos")
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, updatable = false)
    private String numero;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;
    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime data;
    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<ItemPedido> itens = new ArrayList<>();
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private SituacaoPedido situacao = SituacaoPedido.ABERTO;
    @Transient
    private ProcessadorPagamento formaPagamento;

    @Column(name = "metodo_pagamento")
    private String metodoPagamento;

    @Column(name = "comprovante")
    private String comprovante;

    @Column(name = "endereco_entrega")
    private String enderecoEntrega;
    @Column(name = "cep_entrega", length = 8)
    private String cepEntrega;
    @Column(name = "assinatura_checkout")
    private String assinaturaCheckout;
    @Column(name = "pago_em")
    private LocalDateTime pagoEm;
    @Column(name = "enviado_em")
    private LocalDateTime enviadoEm;
    @Column(name = "entregue_em")
    private LocalDateTime entregueEm;
    @Column(name = "cancelado_em")
    private LocalDateTime canceladoEm;

    protected Pedido() {
    }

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
        vincularItem(item);
    }

    public ItemPedido adicionarItemAoRascunho(Produto produto, int quantidade)
            throws EstoqueInsuficienteException, PedidoInvalidoException {
        exigirPedidoEmAberto();
        ItemPedido item = new ItemPedido(produto, quantidade);
        produto.exigirEstoqueDisponivel(quantidade);
        vincularItem(item);
        return item;
    }

    private void vincularItem(ItemPedido item) {
        item.vincularAoPedido(this);
        itens.add(item);
    }

    public void alterarCliente(Cliente cliente) throws PedidoInvalidoException {
        exigirPedidoEmAberto();
        setCliente(cliente);
    }

    public void alterarQuantidade(long itemId, int quantidade)
            throws EstoqueInsuficienteException, PedidoInvalidoException {
        exigirPedidoEmAberto();
        ItemPedido item = encontrarItem(itemId);
        item.getProduto().exigirEstoqueDisponivel(quantidade);
        item.setQuantidade(quantidade);
    }

    public void removerItem(long itemId) throws PedidoInvalidoException {
        exigirPedidoEmAberto();
        itens.remove(encontrarItem(itemId));
    }

    private ItemPedido encontrarItem(long itemId) {
        return itens.stream().filter(item -> Objects.equals(item.getId(), itemId)).findFirst()
                .orElseThrow(() -> new NoSuchElementException("Item " + itemId + " não encontrado neste pedido."));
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
        metodoPagamento = pagamento.getDescricao();
        comprovante = pagamento.getComprovante();
        pagoEm = LocalDateTime.now();
        situacao = SituacaoPedido.PAGO;
        return true;
    }

    public void exigirPedidoEmAberto() throws PedidoInvalidoException {
        if (situacao == SituacaoPedido.CANCELADO) {
            throw new PedidoInvalidoException(numero, "O pedido está cancelado.");
        }
        if (situacao != SituacaoPedido.ABERTO) {
            throw new PedidoInvalidoException(numero, "Este pedido já foi pago. Consulte o comprovante ou abra outro pedido.");
        }
    }

    public void prepararCheckout(String endereco, String cep, String metodo, String assinatura) {
        if (endereco == null || endereco.isBlank() || endereco.strip().length() > 180 || cep == null) {
            throw new IllegalArgumentException("Informe um endereço com número e CEP para a entrega.");
        }
        this.enderecoEntrega = endereco.strip();
        this.cepEntrega = Cliente.normalizarCep(cep);
        this.metodoPagamento = metodo;
        this.assinaturaCheckout = assinatura;
    }

    public void exigirRascunhoEditavel() throws PedidoInvalidoException {
        exigirPedidoEmAberto();
        if (assinaturaCheckout != null) {
            throw new PedidoInvalidoException(numero, "Uma compra registrada pode ser paga ou cancelada.");
        }
    }

    public void mudarSituacao(SituacaoPedido destino) throws PedidoInvalidoException {
        if (destino == situacao) {
            return;
        }
        LocalDateTime agora = LocalDateTime.now();
        if (situacao == SituacaoPedido.PAGO && destino == SituacaoPedido.ENVIADO) {
            enviadoEm = agora;
        } else if (situacao == SituacaoPedido.ENVIADO && destino == SituacaoPedido.ENTREGUE) {
            entregueEm = agora;
        } else if (situacao == SituacaoPedido.ABERTO && destino == SituacaoPedido.CANCELADO) {
            canceladoEm = agora;
        } else {
            throw new PedidoInvalidoException(numero, "A mudança de situação não é permitida.");
        }
        situacao = destino;
    }

    public record Evento(SituacaoPedido situacao, LocalDateTime data) {}

    public List<Evento> getHistorico() {
        var historico = new ArrayList<Evento>();
        historico.add(new Evento(SituacaoPedido.ABERTO, data));
        if (pagoEm != null || situacao == SituacaoPedido.PAGO || enviadoEm != null) {
            historico.add(new Evento(SituacaoPedido.PAGO, pagoEm));
        }
        if (enviadoEm != null) {
            historico.add(new Evento(SituacaoPedido.ENVIADO, enviadoEm));
        }
        if (entregueEm != null) {
            historico.add(new Evento(SituacaoPedido.ENTREGUE, entregueEm));
        }
        if (canceladoEm != null) {
            historico.add(new Evento(SituacaoPedido.CANCELADO, canceladoEm));
        }
        return List.copyOf(historico);
    }

    public BigDecimal calcularValorTotal() {
        BigDecimal total = BigDecimal.ZERO;
        for (ItemPedido item : itens) {
            total = total.add(item.calcularSubtotal());
        }
        return total;
    }

    // Getters
    public Long getId() {
        return id;
    }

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

    public String getMetodoPagamento() {
        return metodoPagamento;
    }

    public String getComprovante() {
        return comprovante;
    }

    public String getEnderecoEntrega() {
        return enderecoEntrega;
    }

    public String getCepEntrega() {
        return cepEntrega;
    }

    public String getAssinaturaCheckout() {
        return assinaturaCheckout;
    }

    public SituacaoPedido getSituacao() {
        return situacao;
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
