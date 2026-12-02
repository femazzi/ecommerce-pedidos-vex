package com.vex.ecommerce.api;

import com.vex.ecommerce.excecao.CadastroDuplicadoException;
import com.vex.ecommerce.excecao.EstoqueInsuficienteException;
import com.vex.ecommerce.excecao.PagamentoRecusadoException;
import com.vex.ecommerce.excecao.PedidoInvalidoException;
import com.vex.ecommerce.modelo.ItemPedido;
import com.vex.ecommerce.modelo.Pedido;
import com.vex.ecommerce.modelo.SituacaoPedido;
import com.vex.ecommerce.servico.ServicoPedido;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/pedidos")
class PedidoController {
    private final ServicoPedido pedidos;

    PedidoController(ServicoPedido pedidos) {
        this.pedidos = pedidos;
    }

    record Cadastro(@NotBlank String numero, @NotNull @Positive Long clienteId) {}
    record Edicao(@NotNull @Positive Long clienteId) {}
    record NovoItem(@NotNull @Positive Long produtoId, @NotNull @Positive Integer quantidade) {}
    record Quantidade(@NotNull @Positive Integer quantidade) {}
    record Pagamento(@NotNull PagamentoSimulado.Metodo metodo, @NotNull PagamentoSimulado.Resultado resultado) {}

    record Item(long id, long produtoId, String nome, int quantidade, BigDecimal precoUnitario, BigDecimal subtotal) {
        static Item de(ItemPedido item) {
            return new Item(item.getId(), item.getProduto().getId(), item.getProduto().getNome(),
                    item.getQuantidade(), item.getPrecoPraticado(), item.calcularSubtotal());
        }
    }

    record Resposta(long id, String numero, long clienteId, String clienteNome, LocalDateTime criadoEm,
                    SituacaoPedido situacao, List<Item> itens, BigDecimal total, String metodoPagamento,
                    String comprovante) {
        static Resposta de(Pedido pedido) {
            return new Resposta(pedido.getId(), pedido.getNumero(), pedido.getCliente().getId(),
                    pedido.getCliente().getNome(), pedido.getData(), pedido.getSituacao(),
                    pedido.getItens().stream().map(Item::de).toList(), pedido.calcularValorTotal(),
                    pedido.getMetodoPagamento(), pedido.getComprovante());
        }
    }

    @GetMapping
    List<Resposta> listar() {
        return pedidos.listar().stream().map(Resposta::de).toList();
    }

    @GetMapping("/{id}")
    Resposta buscar(@PathVariable long id) {
        return Resposta.de(Recursos.exigir(pedidos.buscar(Recursos.id(id)), "Pedido", id));
    }

    @PostMapping
    ResponseEntity<Resposta> cadastrar(@Valid @RequestBody Cadastro entrada) throws CadastroDuplicadoException {
        long id = pedidos.cadastrar(entrada.numero(), entrada.clienteId());
        return Recursos.criado(id, buscar(id));
    }

    @PutMapping("/{id}")
    Resposta atualizar(@PathVariable long id, @Valid @RequestBody Edicao entrada) throws PedidoInvalidoException {
        pedidos.alterarCliente(id, entrada.clienteId());
        return buscar(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@PathVariable long id) throws PedidoInvalidoException {
        pedidos.excluir(id);
    }

    @GetMapping("/{id}/itens")
    List<Item> listarItens(@PathVariable long id) {
        return buscar(id).itens();
    }

    @GetMapping("/{id}/itens/{itemId}")
    Item buscarItem(@PathVariable long id, @PathVariable long itemId) {
        return Item.de(Recursos.exigir(pedidos.buscarItem(Recursos.id(id), Recursos.id(itemId)), "Item", itemId));
    }

    @PostMapping("/{id}/itens")
    ResponseEntity<Item> adicionarItem(@PathVariable long id, @Valid @RequestBody NovoItem entrada)
            throws EstoqueInsuficienteException, PedidoInvalidoException {
        long itemId = pedidos.adicionarItem(id, entrada.produtoId(), entrada.quantidade());
        return Recursos.criado(itemId, buscarItem(id, itemId));
    }

    @PutMapping("/{id}/itens/{itemId}")
    Item alterarItem(@PathVariable long id, @PathVariable long itemId, @Valid @RequestBody Quantidade entrada)
            throws EstoqueInsuficienteException, PedidoInvalidoException {
        pedidos.alterarQuantidade(id, Recursos.id(itemId), entrada.quantidade());
        return buscarItem(id, itemId);
    }

    @DeleteMapping("/{id}/itens/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removerItem(@PathVariable long id, @PathVariable long itemId) throws PedidoInvalidoException {
        pedidos.removerItem(id, Recursos.id(itemId));
    }

    @PostMapping("/{id}/pagamentos")
    Resposta pagar(@PathVariable long id, @Valid @RequestBody Pagamento entrada)
            throws EstoqueInsuficienteException, PedidoInvalidoException, PagamentoRecusadoException {
        pedidos.finalizarPedido(id, new PagamentoSimulado(entrada.metodo(), entrada.resultado()));
        return buscar(id);
    }
}
