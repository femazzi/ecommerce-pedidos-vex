package com.vex.ecommerce.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vex.ecommerce.excecao.CadastroDuplicadoException;
import com.vex.ecommerce.excecao.ConflitoDeEstadoException;
import com.vex.ecommerce.excecao.ECommerceException;
import com.vex.ecommerce.excecao.EstoqueInsuficienteException;
import com.vex.ecommerce.excecao.PagamentoRecusadoException;
import com.vex.ecommerce.excecao.PedidoInvalidoException;
import com.vex.ecommerce.modelo.ItemPedido;
import com.vex.ecommerce.modelo.Pedido;
import com.vex.ecommerce.modelo.SituacaoPedido;
import com.vex.ecommerce.servico.ServicoPedido;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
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
import java.net.URI;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@RestController
@RequestMapping("/api/pedidos")
class PedidoController {
    private final ServicoPedido pedidos;
    private final ObjectMapper json;

    PedidoController(ServicoPedido pedidos, ObjectMapper json) {
        this.pedidos = pedidos;
        this.json = json;
    }

    record Cadastro(@NotBlank String numero, @NotNull @Positive Long clienteId) {}
    record Edicao(@NotNull @Positive Long clienteId) {}
    record NovoItem(@NotNull @Positive Long produtoId, @NotNull @Positive Integer quantidade) {}
    record Quantidade(@NotNull @Positive Integer quantidade) {}
    record Pagamento(@NotNull PagamentoSimulado.Metodo metodo, @NotNull PagamentoSimulado.Resultado resultado) {}
    enum ResultadoCompra { APROVADO, RECUSADO, PENDENTE }
    record Endereco(@NotBlank @Size(max = 180) String linha, @NotBlank @Size(max = 9) String cep) {}
    record ItemCompra(@NotNull @Positive Long produtoId, @NotNull @Positive @Max(999) Integer quantidade,
                      @NotNull @Positive BigDecimal precoEsperado) {}
    record Checkout(@NotNull @Positive Long clienteId, @NotNull @Valid Endereco endereco,
                    @NotNull PagamentoSimulado.Metodo metodo, @NotNull ResultadoCompra resultado,
                    @NotNull @Size(min = 1, max = 100) List<@NotNull @Valid ItemCompra> itens) {}
    record AlterarSituacao(@NotNull SituacaoPedido situacao) {}

    record Item(long id, long produtoId, String nome, int quantidade, BigDecimal precoUnitario, BigDecimal subtotal) {
        static Item de(ItemPedido item) {
            return new Item(item.getId(), item.getProduto().getId(), item.getProduto().getNome(),
                    item.getQuantidade(), item.getPrecoPraticado(), item.calcularSubtotal());
        }

        @JsonProperty
        public String precoUnitarioExato() {
            return precoUnitario.toPlainString();
        }

        @JsonProperty
        public String subtotalExato() {
            return subtotal.toPlainString();
        }
    }

    record Resposta(long id, String numero, long clienteId, String clienteNome, LocalDateTime criadoEm,
                    SituacaoPedido situacao, List<Item> itens, BigDecimal total, String metodoPagamento,
                    String comprovante, Endereco endereco, List<Pedido.Evento> historico) {
        @JsonProperty
        public String totalExato() {
            return total.toPlainString();
        }

        static Resposta de(Pedido pedido) {
            Endereco endereco = pedido.getEnderecoEntrega() == null ? null
                    : new Endereco(pedido.getEnderecoEntrega(), pedido.getCepEntrega());
            return new Resposta(pedido.getId(), pedido.getNumero(), pedido.getCliente().getId(),
                    pedido.getCliente().getNome(), pedido.getData(), pedido.getSituacao(),
                    pedido.getItens().stream().map(Item::de).toList(), pedido.calcularValorTotal(),
                    pedido.getMetodoPagamento(), pedido.getComprovante(), endereco, pedido.getHistorico());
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

    @PutMapping("/checkout/{chave}")
    ResponseEntity<Resposta> checkout(@PathVariable UUID chave, @Valid @RequestBody Checkout entrada)
            throws ECommerceException, JsonProcessingException, NoSuchAlgorithmException {
        String numero = "WEB-" + chave;
        String assinatura = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(json.writeValueAsBytes(entrada)));
        var existente = pedidos.buscarCheckout(numero);
        if (existente.isPresent()) {
            return repetir(existente.get(), assinatura);
        }

        PagamentoSimulado pagamento = switch (entrada.resultado()) {
            case PENDENTE -> null;
            case APROVADO -> new PagamentoSimulado(entrada.metodo(), PagamentoSimulado.Resultado.APROVADO);
            case RECUSADO -> new PagamentoSimulado(entrada.metodo(), PagamentoSimulado.Resultado.RECUSADO);
        };
        var itens = entrada.itens().stream().map(item ->
                new ServicoPedido.ItemCompra(item.produtoId(), item.quantidade(), item.precoEsperado())).toList();
        long id;
        try {
            id = pedidos.realizarCheckout(numero, entrada.clienteId(), entrada.endereco().linha(),
                    entrada.endereco().cep(), itens, entrada.metodo().name(), assinatura, pagamento);
        } catch (CadastroDuplicadoException duplicado) {
            var concorrente = pedidos.buscarCheckout(numero);
            if (concorrente.isEmpty()) {
                throw duplicado;
            }
            return repetir(concorrente.get(), assinatura);
        }
        return ResponseEntity.created(URI.create("/api/pedidos/" + id)).body(buscar(id));
    }

    @GetMapping("/checkout/{chave}")
    Resposta recuperarCheckout(@PathVariable UUID chave) {
        return pedidos.buscarCheckout("WEB-" + chave).map(Resposta::de)
                .orElseThrow(() -> new NoSuchElementException("Compra não encontrada."));
    }

    @PutMapping("/{id}/situacao")
    Resposta mudarSituacao(@PathVariable long id, @Valid @RequestBody AlterarSituacao entrada)
            throws ECommerceException {
        if (entrada.situacao() == SituacaoPedido.PAGO) {
            var pedido = buscar(id);
            if (pedido.situacao() == SituacaoPedido.PAGO) {
                return pedido;
            }
            if (pedido.situacao() != SituacaoPedido.ABERTO) {
                throw new PedidoInvalidoException(pedido.numero(), "Somente pedidos em aberto podem ser pagos.");
            }
            if (pedido.metodoPagamento() == null) {
                throw new ConflitoDeEstadoException("Informe a forma de pagamento antes de confirmar.");
            }
            pedidos.finalizarPedido(id, new PagamentoSimulado(PagamentoSimulado.Metodo.valueOf(pedido.metodoPagamento()),
                    PagamentoSimulado.Resultado.APROVADO));
        } else {
            pedidos.mudarSituacao(id, entrada.situacao());
        }
        return buscar(id);
    }

    private ResponseEntity<Resposta> repetir(Pedido pedido, String assinatura) {
        if (!assinatura.equals(pedido.getAssinaturaCheckout())) {
            throw new ConflitoDeEstadoException("Esta chave de compra já está vinculada a outros dados.");
        }
        return ResponseEntity.ok(Resposta.de(pedido));
    }
}
