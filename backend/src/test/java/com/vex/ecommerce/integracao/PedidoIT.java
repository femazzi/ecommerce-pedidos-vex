package com.vex.ecommerce.integracao;

import com.vex.ecommerce.modelo.Cliente;
import com.vex.ecommerce.modelo.Pedido;
import com.vex.ecommerce.modelo.Produto;
import com.vex.ecommerce.modelo.SituacaoPedido;
import com.vex.ecommerce.modelo.pagamento.Pix;
import com.vex.ecommerce.modelo.pagamento.TipoChavePix;
import com.vex.ecommerce.servico.Cadastro;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PedidoIT {

    private final Cadastro cadastro = new Cadastro();
    private final Cliente cliente =
            new Cliente("Ana", "529.982.247-25", "ana@example.com", "11999999999", "Rua A");
    private final Produto teclado = new Produto("P-01", "Teclado", new BigDecimal("35.90"), 5);
    private final Produto mouse = new Produto("P-02", "Mouse", new BigDecimal("18.20"), 2);

    @BeforeEach
    void prepararCadastro() throws Exception {
        cadastro.cadastrarCliente(cliente);
        cadastro.cadastrarProduto(teclado);
        cadastro.cadastrarProduto(mouse);
    }

    @Test
    @DisplayName("Conclui o pedido de cliente cadastrado com itens, Pix e comprovante")
    void aprovaPedidoCompleto() throws Exception {
        Pedido pedido = new Pedido("PED-IT-01", cadastro.buscarCliente("52998224725"));
        pedido.adicionarItem(teclado, 2);
        pedido.adicionarItem(mouse);
        BigDecimal valor = new BigDecimal("90.00");
        Pix pix = new Pix(valor, "vendas@example.com", TipoChavePix.EMAIL);

        assertTrue(pedido.pagar(pix));

        assertAll(
                () -> assertEquals("PED-IT-01", pedido.getNumero()),
                () -> assertNotNull(pedido.getData()),
                () -> assertSame(cliente, pedido.getCliente()),
                () -> assertEquals(2, pedido.getItens().size()),
                () -> assertEquals(0, valor.compareTo(pedido.calcularValorTotal())),
                () -> assertEquals(SituacaoPedido.PAGO, pedido.getSituacao()),
                () -> assertSame(pix, pedido.getFormaPagamento()),
                () -> assertNotNull(pedido.getFormaPagamento().getComprovante()),
                () -> assertEquals(3, teclado.getQuantidadeEmEstoque()),
                () -> assertEquals(1, mouse.getQuantidadeEmEstoque()));
        String resumo = pedido.toString();
        assertAll(
                () -> assertTrue(resumo.contains("PED-IT-01")),
                () -> assertTrue(resumo.contains("Teclado")),
                () -> assertTrue(resumo.contains("Mouse")));
    }
}
