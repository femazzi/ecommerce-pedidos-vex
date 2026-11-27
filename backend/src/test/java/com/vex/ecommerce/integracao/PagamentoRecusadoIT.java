package com.vex.ecommerce.integracao;

import com.vex.ecommerce.excecao.PagamentoRecusadoException;
import com.vex.ecommerce.excecao.PedidoInvalidoException;
import com.vex.ecommerce.modelo.Cliente;
import com.vex.ecommerce.modelo.Pedido;
import com.vex.ecommerce.modelo.Produto;
import com.vex.ecommerce.modelo.SituacaoPedido;
import com.vex.ecommerce.modelo.pagamento.Boleto;
import com.vex.ecommerce.modelo.pagamento.Pix;
import com.vex.ecommerce.modelo.pagamento.ProcessadorPagamento;
import com.vex.ecommerce.modelo.pagamento.TipoChavePix;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class PagamentoRecusadoIT {

    private final Cliente cliente =
            new Cliente("Ana", "529.982.247-25", "ana@example.com", "11999999999", "Rua A");
    private final Pedido pedido = new Pedido("PED-IT-02", cliente);
    private final BigDecimal total = new BigDecimal("60.00");
    private final Produto produto = new Produto("P-01", "Teclado", new BigDecimal("30.00"), 5);

    @Test
    @DisplayName("Preserva itens e estoque após recusa e permite pagar com outro meio")
    void recusaPagamentoSemAlterarPedido() throws Exception {
        pedido.adicionarItem(produto, 2);
        int estoqueAntesDoPagamento = produto.getQuantidadeEmEstoque();
        ProcessadorPagamento processador = mock(ProcessadorPagamento.class);
        when(processador.processar(total)).thenReturn(false);
        when(processador.getDescricao()).thenReturn("Cartão simulado");

        PagamentoRecusadoException erro = assertThrows(PagamentoRecusadoException.class,
                () -> pedido.pagar(processador));

        assertAll(
                () -> assertEquals("PED-IT-02", erro.getNumeroPedido()),
                () -> assertEquals("Cartão simulado", erro.getFormaPagamento()),
                () -> assertEquals(0, total.compareTo(erro.getValor())),
                () -> assertEquals(SituacaoPedido.ABERTO, pedido.getSituacao()),
                () -> assertNull(pedido.getFormaPagamento()),
                () -> assertEquals(2, pedido.getItens().get(0).getQuantidade()),
                () -> assertEquals(0, total.compareTo(pedido.calcularValorTotal())),
                () -> assertEquals(estoqueAntesDoPagamento, produto.getQuantidadeEmEstoque()));

        Pix pix = new Pix(total, "vendas@example.com", TipoChavePix.EMAIL);
        assertTrue(pedido.pagar(pix));
        assertAll(
                () -> assertEquals(SituacaoPedido.PAGO, pedido.getSituacao()),
                () -> assertSame(pix, pedido.getFormaPagamento()),
                () -> assertEquals(estoqueAntesDoPagamento, produto.getQuantidadeEmEstoque()));

        verify(processador).getComprovante();
        verify(processador).processar(total);
        verify(processador).getDescricao();
        verifyNoMoreInteractions(processador);
    }

    @Test
    @DisplayName("Bloqueia pedido vazio antes de acionar o processador")
    void bloqueiaPedidoVazioAntesDoPagamento() {
        ProcessadorPagamento processador = mock(ProcessadorPagamento.class);

        assertThrows(PedidoInvalidoException.class, () -> pedido.pagar(processador));

        verify(processador, never()).processar(any(BigDecimal.class));
        assertEquals(SituacaoPedido.ABERTO, pedido.getSituacao());
    }

    @Test
    @DisplayName("Efetiva o mesmo boleto depois da compensação")
    void concluiBoletoAposCompensacao() throws Exception {
        pedido.adicionarItem(produto, 2);
        Boleto boleto = new Boleto(total, "123", LocalDate.now().plusDays(2));

        assertThrows(PagamentoRecusadoException.class, () -> pedido.pagar(boleto));
        assertNull(boleto.getComprovante());
        assertNull(pedido.getFormaPagamento());

        boleto.compensar();
        assertTrue(pedido.pagar(boleto));

        assertAll(
                () -> assertEquals(SituacaoPedido.PAGO, pedido.getSituacao()),
                () -> assertSame(boleto, pedido.getFormaPagamento()),
                () -> assertNotNull(boleto.getComprovante()),
                () -> assertEquals(3, produto.getQuantidadeEmEstoque()));
    }
}
