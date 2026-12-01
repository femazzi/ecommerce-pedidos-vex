package com.vex.ecommerce.integracao;

import com.vex.ecommerce.modelo.Cliente;
import com.vex.ecommerce.modelo.Pedido;
import com.vex.ecommerce.modelo.Produto;
import com.vex.ecommerce.modelo.SituacaoPedido;
import com.vex.ecommerce.persistencia.ClienteDao;
import com.vex.ecommerce.persistencia.ConexaoJdbc;
import com.vex.ecommerce.persistencia.ItemPedidoDao;
import com.vex.ecommerce.persistencia.PedidoDao;
import com.vex.ecommerce.persistencia.PersistenciaException;
import com.vex.ecommerce.persistencia.ProdutoDao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Objects;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class PersistenciaJdbcIT {

    @Test
    @DisplayName("Grava e recupera produtos, clientes, pedidos e itens em PostgreSQL")
    void gravaERecuperaAgregado() throws Exception {
        String url = System.getenv("VEX_TEST_DB_URL");
        assumeTrue(url != null && !url.isBlank(), "Defina VEX_TEST_DB_URL para executar o teste PostgreSQL.");
        String usuario = System.getenv("VEX_TEST_DB_USUARIO");
        String senha = System.getenv("VEX_TEST_DB_SENHA");
        String schema = "vex_it_" + UUID.randomUUID().toString().replace("-", "");

        var servidor = new ConexaoJdbc(url, usuario, senha);
        try (var banco = servidor.abrir(); var comando = banco.createStatement()) {
            comando.execute("CREATE SCHEMA " + schema);
            try {
                String separador = url.contains("?") ? "&" : "?";
                var conexao = new ConexaoJdbc(url + separador + "currentSchema=" + schema, usuario, senha);
                aplicarSchema(conexao);
                verificarPersistencia(conexao);
            } finally {
                comando.execute("DROP SCHEMA " + schema + " CASCADE");
            }
        }
    }

    private void aplicarSchema(ConexaoJdbc conexao) throws Exception {
        try (var arquivo = Objects.requireNonNull(getClass().getResourceAsStream("/schema.sql"));
             var banco = conexao.abrir();
             var comando = banco.createStatement()) {
            comando.execute(new String(arquivo.readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    private void verificarPersistencia(ConexaoJdbc conexao) throws Exception {
        var produtos = new ProdutoDao(conexao);
        var clientes = new ClienteDao(conexao);
        var pedidos = new PedidoDao(conexao);
        var itens = new ItemPedidoDao(conexao);

        BigDecimal precoOriginal = new BigDecimal("49.907");
        Produto produto = new Produto("P-01", "Teclado", precoOriginal, 5);
        produto.setDescricao("Teclado USB");
        long produtoId = produtos.inserir(produto);
        Cliente cliente = new Cliente("Ana", "529.982.247-25", "ana@example.com", "11999999999", "Rua A");
        long clienteId = clientes.inserir(cliente);
        Pedido pedido = new Pedido("PED-A12", cliente);
        pedido.adicionarItem(produto, 2);
        produto.setPreco(new BigDecimal("53.00"));
        long pedidoId = pedidos.inserir(pedido);

        Produto produtoSalvo = produtos.buscarPorId(produtoId).orElseThrow();
        Cliente clienteSalvo = clientes.buscarPorId(clienteId).orElseThrow();
        var pedidoSalvo = pedidos.buscarPorId(pedidoId).orElseThrow();
        var itensSalvos = itens.listarPorPedido(pedidoId);

        assertEquals(1, itensSalvos.size());
        var itemSalvo = itensSalvos.get(0);
        assertAll(
                () -> assertTrue(produtoId > 0 && clienteId > 0 && pedidoId > 0 && itemSalvo.id() > 0),
                () -> assertEquals("Teclado USB", produtoSalvo.getDescricao()),
                () -> assertEquals(5, produtoSalvo.getQuantidadeEmEstoque()),
                () -> assertEquals("52998224725", clienteSalvo.getCpf()),
                () -> assertEquals("ana@example.com", clienteSalvo.getEmail()),
                () -> assertEquals("PED-A12", pedidoSalvo.numero()),
                () -> assertEquals(clienteId, pedidoSalvo.clienteId()),
                () -> assertTrue(Duration.between(pedido.getData(), pedidoSalvo.criadoEm()).abs()
                        .compareTo(Duration.ofNanos(1_000)) <= 0),
                () -> assertEquals(SituacaoPedido.ABERTO, pedidoSalvo.situacao()),
                () -> assertEquals(produtoId, itemSalvo.produtoId()),
                () -> assertEquals(2, itemSalvo.quantidade()),
                () -> assertEquals(0, precoOriginal.compareTo(itemSalvo.precoPraticado())),
                () -> assertTrue(pedidos.buscarPorId(Long.MAX_VALUE).isEmpty()));

        PersistenciaException erro = assertThrows(PersistenciaException.class, () -> produtos.inserir(produto));
        assertEquals("23505", assertInstanceOf(SQLException.class, erro.getCause()).getSQLState());
    }
}
