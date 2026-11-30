package com.vex.ecommerce.modelo;

import com.vex.ecommerce.excecao.EstoqueInsuficienteException;
import com.vex.ecommerce.excecao.PagamentoRecusadoException;
import com.vex.ecommerce.excecao.PedidoInvalidoException;
import com.vex.ecommerce.modelo.pagamento.Boleto;
import com.vex.ecommerce.modelo.pagamento.CartaoCredito;
import com.vex.ecommerce.modelo.pagamento.Pix;
import com.vex.ecommerce.modelo.pagamento.TipoChavePix;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PedidoTest {

    private final Cliente cliente =
            new Cliente("Ana", "529.982.247-25", "ana@example.com", "11999999999", "Rua A");
    private final Pedido pedido = new Pedido("PED-01", cliente);
    private final Produto produto = new Produto("P-01", "Teclado", new BigDecimal("20.00"), 3);

    @Test
    @DisplayName("Inicia aberto, com cliente e sem pagamento")
    void iniciaAberto() {
        assertAll(
                () -> assertSame(cliente, pedido.getCliente()),
                () -> assertEquals(SituacaoPedido.ABERTO, pedido.getSituacao()),
                () -> assertTrue(pedido.getItens().isEmpty()),
                () -> assertNull(pedido.getFormaPagamento()));
    }

    @Test
    @DisplayName("Soma preços praticados distintos e protege a lista de itens")
    void somaItensEProtegeLista() throws Exception {
        pedido.adicionarItem(produto, 2);
        produto.setPreco(new BigDecimal("25.00"));
        pedido.adicionarItem(produto);
        assertAll(
                () -> assertEquals(2, pedido.getItens().size()),
                () -> assertEquals(0, new BigDecimal("65.00").compareTo(pedido.calcularValorTotal())),
                () -> assertEquals(0, produto.getQuantidadeEmEstoque()),
                () -> assertThrows(UnsupportedOperationException.class, () -> pedido.getItens().clear()));
    }

    @Test
    @DisplayName("Vincula o Pix aprovado e fornece comprovante")
    void pagaComPix() throws Exception {
        pedido.adicionarItem(produto);
        Pix pix = new Pix(new BigDecimal("20"), "pagamento@example.com", TipoChavePix.EMAIL);
        assertTrue(pedido.pagarCom(pix));
        assertAll(
                () -> assertEquals(SituacaoPedido.PAGO, pedido.getSituacao()),
                () -> assertSame(pix, pedido.getFormaPagamento()),
                () -> assertNotNull(pix.getComprovante()));
    }

    @Test
    @DisplayName("Recusa produto ausente e quantidade inválida sem mexer no pedido")
    void validaInclusao() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> pedido.adicionarItem(null, 1)),
                () -> assertThrows(IllegalArgumentException.class, () -> pedido.adicionarItem(produto, 0)),
                () -> assertThrows(IllegalArgumentException.class, () -> pedido.adicionarItem(produto, -1)),
                () -> assertTrue(pedido.getItens().isEmpty()),
                () -> assertEquals(3, produto.getQuantidadeEmEstoque()));
    }

    @Test
    @DisplayName("Preserva pedido e estoque quando a quantidade é indisponível")
    void preservaEstadoSeFaltarEstoque() {
        assertThrows(EstoqueInsuficienteException.class, () -> pedido.adicionarItem(produto, 4));
        assertTrue(pedido.getItens().isEmpty());
        assertEquals(3, produto.getQuantidadeEmEstoque());
    }

    @Test
    @DisplayName("Exige pelo menos um item para pagar")
    void impedePagarPedidoVazio() {
        Pix pix = new Pix(BigDecimal.ONE, "pagamento@example.com", TipoChavePix.EMAIL);
        PedidoInvalidoException erro = assertThrows(PedidoInvalidoException.class, () -> pedido.pagar(pix));
        assertEquals("PED-01", erro.getNumeroPedido());
        assertNull(pix.getComprovante());
    }

    @Test
    @DisplayName("Recusa pagamento ausente ou com valor divergente")
    void rejeitaPagamentoInvalido() throws Exception {
        pedido.adicionarItem(produto);
        Pix pix = new Pix(new BigDecimal("19.99"), "pagamento@example.com", TipoChavePix.EMAIL);
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> pedido.pagar(null)),
                () -> assertThrows(IllegalArgumentException.class, () -> pedido.pagar(pix)),
                () -> assertEquals(SituacaoPedido.ABERTO, pedido.getSituacao()),
                () -> assertNull(pix.getComprovante()));
    }

    @Test
    @DisplayName("Mantém pedido aberto sem comprovante para cartão recusado ou boleto pendente")
    void preservaPedidoSeRecusado() throws Exception {
        pedido.adicionarItem(produto);
        CartaoCredito cartao = new CartaoCredito(new BigDecimal("20"), "**** 1000", "Visa", 1, BigDecimal.TEN);
        Boleto boleto = new Boleto(new BigDecimal("20"), "123", LocalDate.now().plusDays(2));
        PagamentoRecusadoException erro = assertThrows(PagamentoRecusadoException.class, () -> pedido.pagar(cartao));
        assertThrows(PagamentoRecusadoException.class, () -> pedido.pagar(boleto));
        assertAll(
                () -> assertEquals("PED-01", erro.getNumeroPedido()),
                () -> assertEquals(cartao.getDescricao(), erro.getFormaPagamento()),
                () -> assertEquals(0, new BigDecimal("20").compareTo(erro.getValor())),
                () -> assertEquals(SituacaoPedido.ABERTO, pedido.getSituacao()),
                () -> assertNull(pedido.getFormaPagamento()),
                () -> assertNull(cartao.getComprovante()),
                () -> assertNull(boleto.getComprovante()),
                () -> assertEquals(2, produto.getQuantidadeEmEstoque()));
    }

    @Test
    @DisplayName("Bloqueia alterações e novo pagamento depois da aprovação")
    void protegePedidoPago() throws Exception {
        pedido.adicionarItem(produto);
        Pix pix = new Pix(new BigDecimal("20"), "pagamento@example.com", TipoChavePix.EMAIL);
        pedido.pagar(pix);
        assertAll(
                () -> assertThrows(PedidoInvalidoException.class, () -> pedido.adicionarItem(produto)),
                () -> assertThrows(PedidoInvalidoException.class, () -> pedido.pagar(pix)),
                () -> assertSame(pix, pedido.getFormaPagamento()),
                () -> assertEquals(2, produto.getQuantidadeEmEstoque()));
    }

    @Test
    @DisplayName("Impede uso do mesmo pagamento em dois pedidos")
    void impedeReutilizacao() throws Exception {
        pedido.adicionarItem(produto);
        Pix pix = new Pix(new BigDecimal("20"), "pagamento@example.com", TipoChavePix.EMAIL);
        pedido.pagar(pix);

        Pedido segundo = new Pedido("PED-02", cliente);
        segundo.adicionarItem(produto);
        assertThrows(PedidoInvalidoException.class, () -> segundo.pagar(pix));
        assertAll(
                () -> assertSame(pix, pedido.getFormaPagamento()),
                () -> assertEquals(SituacaoPedido.ABERTO, segundo.getSituacao()),
                () -> assertNull(segundo.getFormaPagamento()),
                () -> assertEquals(1, produto.getQuantidadeEmEstoque()));
    }
}
