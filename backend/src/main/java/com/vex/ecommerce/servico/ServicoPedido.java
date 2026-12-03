package com.vex.ecommerce.servico;

import com.vex.ecommerce.excecao.CadastroDuplicadoException;
import com.vex.ecommerce.excecao.ConflitoDeEstadoException;
import com.vex.ecommerce.excecao.ECommerceException;
import com.vex.ecommerce.excecao.EstoqueInsuficienteException;
import com.vex.ecommerce.excecao.PagamentoRecusadoException;
import com.vex.ecommerce.excecao.PedidoInvalidoException;
import com.vex.ecommerce.modelo.Cliente;
import com.vex.ecommerce.modelo.ItemPedido;
import com.vex.ecommerce.modelo.Pedido;
import com.vex.ecommerce.modelo.Produto;
import com.vex.ecommerce.modelo.SituacaoPedido;
import com.vex.ecommerce.modelo.pagamento.ProcessadorPagamento;
import com.vex.ecommerce.persistencia.ClienteRepository;
import com.vex.ecommerce.persistencia.ItemPedidoRepository;
import com.vex.ecommerce.persistencia.PedidoRepository;
import com.vex.ecommerce.persistencia.ProdutoRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
@Transactional(rollbackFor = ECommerceException.class)
public class ServicoPedido {
    private final PedidoRepository pedidos;
    private final ItemPedidoRepository itens;
    private final ClienteRepository clientes;
    private final ProdutoRepository produtos;

    public ServicoPedido(PedidoRepository pedidos, ItemPedidoRepository itens,
                        ClienteRepository clientes, ProdutoRepository produtos) {
        this.pedidos = pedidos;
        this.itens = itens;
        this.clientes = clientes;
        this.produtos = produtos;
    }

    public long cadastrar(String numero, long clienteId) throws CadastroDuplicadoException {
        var pedido = new Pedido(numero, obterCliente(clienteId));
        return gravarNovo(pedido);
    }

    private long gravarNovo(Pedido pedido) throws CadastroDuplicadoException {
        try {
            return pedidos.saveAndFlush(pedido).getId();
        } catch (DataIntegrityViolationException erro) {
            if (erro.getCause() instanceof org.hibernate.exception.ConstraintViolationException violacao
                    && "pedidos_numero_key".equals(violacao.getConstraintName())) {
                throw new CadastroDuplicadoException("pedido", "número");
            }
            throw new ConflitoDeEstadoException("Não foi possível vincular o pedido ao cliente "
                    + pedido.getCliente().getId() + ".", erro);
        }
    }

    public record ItemCompra(long produtoId, int quantidade, BigDecimal precoEsperado) {}

    public long realizarCheckout(String numero, long clienteId, String endereco, String cep,
                                  List<ItemCompra> itensCompra, String metodo, String assinatura,
                                  ProcessadorPagamento pagamento) throws ECommerceException {
        Pedido pedido = new Pedido(numero, obterCliente(clienteId));
        pedido.prepararCheckout(endereco, cep, metodo, assinatura);
        long id = gravarNovo(pedido);

        // Tanto o checkout quanto a finalização de rascunho bloqueiam produtos em ordem de ID.
        var produtosIncluidos = new HashSet<Long>();
        for (ItemCompra item : itensCompra.stream().sorted(Comparator.comparingLong(ItemCompra::produtoId)).toList()) {
            if (!produtosIncluidos.add(item.produtoId())) {
                throw new IllegalArgumentException("Cada produto deve aparecer uma única vez no checkout.");
            }
            Produto produto = produtos.findParaAlterarById(item.produtoId()).filter(Produto::isAtivo)
                    .orElseThrow(() -> new NoSuchElementException("Produto ativo não encontrado: " + item.produtoId()));
            if (produto.getPreco().compareTo(item.precoEsperado()) != 0) {
                throw new ConflitoDeEstadoException("O preço mudou. Revise os itens no carrinho.");
            }
            pedido.adicionarItemAoRascunho(produto, item.quantidade());
        }
        if (pagamento != null) {
            baixarEstoqueEPagar(pedido, pagamento);
        }
        return id;
    }

    @Transactional(readOnly = true)
    public Optional<Pedido> buscarCheckout(String numero) {
        return pedidos.findByNumero(numero).filter(pedido -> pedido.getAssinaturaCheckout() != null);
    }

    @Transactional(readOnly = true)
    public Optional<Pedido> buscar(long id) {
        return pedidos.findDetalhadoById(id);
    }

    @Transactional(readOnly = true)
    public List<Pedido> listar() {
        return pedidos.findAllByOrderByIdDesc();
    }

    @Transactional(readOnly = true)
    public Optional<ItemPedido> buscarItem(long pedidoId, long itemId) {
        return itens.findByIdAndPedidoId(itemId, pedidoId);
    }

    public void alterarCliente(long pedidoId, long clienteId) throws PedidoInvalidoException {
        rascunhoEditavel(pedidoId).alterarCliente(obterCliente(clienteId));
    }

    public long adicionarItem(long pedidoId, long produtoId, int quantidade)
            throws EstoqueInsuficienteException, PedidoInvalidoException {
        Pedido pedido = rascunhoEditavel(pedidoId);
        Produto produto = produtos.findByIdAndAtivoTrue(produtoId)
                .orElseThrow(() -> new NoSuchElementException("Produto ativo não encontrado: " + produtoId));
        ItemPedido item = pedido.adicionarItemAoRascunho(produto, quantidade);
        pedidos.flush();
        return item.getId();
    }

    public void alterarQuantidade(long pedidoId, long itemId, int quantidade)
            throws EstoqueInsuficienteException, PedidoInvalidoException {
        rascunhoEditavel(pedidoId).alterarQuantidade(itemId, quantidade);
    }

    public void removerItem(long pedidoId, long itemId) throws PedidoInvalidoException {
        rascunhoEditavel(pedidoId).removerItem(itemId);
    }

    public void excluir(long id) throws PedidoInvalidoException {
        pedidos.delete(rascunhoEditavel(id));
    }

    public void mudarSituacao(long id, SituacaoPedido situacao) throws PedidoInvalidoException {
        pedidoParaAlterar(id).mudarSituacao(situacao);
    }

    public void finalizarPedido(long id, ProcessadorPagamento pagamento)
            throws EstoqueInsuficienteException, PedidoInvalidoException, PagamentoRecusadoException {
        Pedido pedido = pedidoParaAlterar(id);
        pedido.exigirPedidoEmAberto();

        // Adquire os bloqueios em ordem de ID antes de carregar os produtos dos itens.
        for (Long produtoId : itens.listarIdsDosProdutos(id)) {
            produtos.findParaAlterarById(produtoId).orElseThrow();
        }
        baixarEstoqueEPagar(pedido, pagamento);
    }

    private void baixarEstoqueEPagar(Pedido pedido, ProcessadorPagamento pagamento)
            throws EstoqueInsuficienteException, PedidoInvalidoException, PagamentoRecusadoException {
        for (ItemPedido item : pedido.getItens()) {
            item.getProduto().baixarEstoque(item.getQuantidade());
        }
        pedido.pagar(pagamento);
    }

    private Pedido rascunhoEditavel(long id) throws PedidoInvalidoException {
        Pedido pedido = pedidoParaAlterar(id);
        pedido.exigirRascunhoEditavel();
        return pedido;
    }

    private Pedido pedidoParaAlterar(long id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Informe um ID positivo: " + id);
        }
        return pedidos.findParaAlterarById(id).orElseThrow(() -> new NoSuchElementException("Pedido não encontrado: " + id));
    }

    private Cliente obterCliente(long id) {
        return clientes.findById(id).orElseThrow(() -> new NoSuchElementException("Cliente não encontrado: " + id));
    }
}
