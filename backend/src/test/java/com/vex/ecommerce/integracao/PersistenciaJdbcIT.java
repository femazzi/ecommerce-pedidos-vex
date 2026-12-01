package com.vex.ecommerce.integracao;

import com.vex.ecommerce.modelo.Cliente;
import com.vex.ecommerce.modelo.Pedido;
import com.vex.ecommerce.modelo.Produto;
import com.vex.ecommerce.modelo.SituacaoPedido;
import com.vex.ecommerce.modelo.pagamento.Pix;
import com.vex.ecommerce.modelo.pagamento.TipoChavePix;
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
        comSchema(this::verificarPersistencia);
    }

    @Test
    void completaCrudEAplicaAsPoliticasDeExclusao() throws Exception {
        comSchema(conexao -> {
            var produtos = new ProdutoDao(conexao);
            var clientes = new ClienteDao(conexao);
            var pedidos = new PedidoDao(conexao);
            var itens = new ItemPedidoDao(conexao);
            var produto = produto("P-CRUD", 10);
            long produtoId = produtos.inserir(produto);
            var cliente = cliente("52998224725");
            long clienteId = clientes.inserir(cliente);
            var outroCliente = cliente("11144477735");
            long outroClienteId = clientes.inserir(outroCliente);

            produto.setPreco(new BigDecimal("35.50"));
            produtos.atualizar(produtoId, produto);
            assertEquals(0, produto.getPreco().compareTo(produtos.buscarPorId(produtoId).orElseThrow().getPreco()));
            cliente.setEmail("novo@example.com");
            clientes.atualizar(clienteId, cliente);
            assertEquals("novo@example.com", clientes.buscarPorId(clienteId).orElseThrow().getEmail());

            long pedidoId = pedidos.inserir(new Pedido("CRUD", cliente));
            assertTrue(assertThrows(PersistenciaException.class, () -> clientes.excluir(clienteId))
                    .getMessage().contains("possui pedidos"));
            var rascunho = new Pedido("CRUD", outroCliente);
            pedidos.atualizar(pedidoId, rascunho);
            assertEquals(outroClienteId, pedidos.buscarPorId(pedidoId).orElseThrow().clienteId());
            clientes.excluir(clienteId);
            assertTrue(clientes.buscarPorId(clienteId).isEmpty());

            rascunho.adicionarItem(produto, 1);
            long itemId = itens.inserir(new ItemPedidoDao.NovoItem(pedidoId, rascunho.getItens().get(0)));
            produto.setPreco(new BigDecimal("50.00"));
            rascunho.adicionarItem(produto, 3);
            var entrada = new ItemPedidoDao.NovoItem(pedidoId, rascunho.getItens().get(1));
            itens.atualizar(itemId, entrada);
            var itemSalvo = itens.buscarPorId(itemId).orElseThrow();
            assertEquals(3, itemSalvo.quantidade());
            assertEquals(0, new BigDecimal("35.50").compareTo(itemSalvo.precoPraticado()));
            itens.excluir(itemId);
            assertTrue(itens.buscarPorId(itemId).isEmpty());

            long itemEmHistorico = itens.inserir(entrada);
            produtos.excluir(produtoId);
            assertTrue(produtos.buscarPorId(produtoId).isEmpty());
            assertEquals(produtoId, itens.buscarPorId(itemEmHistorico).orElseThrow().produtoId());
            assertThrows(PersistenciaException.class, () -> itens.inserir(entrada));
            pedidos.excluir(pedidoId);
            assertTrue(pedidos.buscarPorId(pedidoId).isEmpty());
            assertTrue(itens.buscarPorId(itemEmHistorico).isEmpty());

            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> produtos.excluir(0)),
                    () -> assertThrows(IllegalArgumentException.class, () -> clientes.atualizar(0, cliente)),
                    () -> assertThrows(IllegalArgumentException.class, () -> pedidos.excluir(-1)),
                    () -> assertThrows(IllegalArgumentException.class, () -> itens.atualizar(0, entrada)),
                    () -> assertThrows(PersistenciaException.class, () -> produtos.atualizar(produtoId, produto)),
                    () -> assertThrows(PersistenciaException.class, () -> clientes.excluir(clienteId)),
                    () -> assertThrows(PersistenciaException.class, () -> pedidos.atualizar(pedidoId, rascunho)),
                    () -> assertThrows(PersistenciaException.class, () -> itens.excluir(itemId)));
        });
    }

    @Test
    void finalizaPedidoPagoEBloqueiaAlteracoesNoHistorico() throws Exception {
        comSchema(conexao -> {
            var produtos = new ProdutoDao(conexao);
            var clientes = new ClienteDao(conexao);
            var pedidos = new PedidoDao(conexao);
            var itens = new ItemPedidoDao(conexao);
            var produto = produto("P-PAGO", 5);
            long produtoId = produtos.inserir(produto);
            var cliente = cliente("52998224725");
            clientes.inserir(cliente);
            var pedido = new Pedido("PAGO", cliente);
            pedido.adicionarItem(produto, 2);
            long idRascunho = pedidos.inserir(pedido);
            pedido.adicionarItem(produto, 1);
            pagar(pedido);

            long id = pedidos.finalizar(pedido);
            assertEquals(idRascunho, id);
            var itensGravados = itens.listarPorPedido(id);
            assertEquals(2, itensGravados.size());
            assertEquals(SituacaoPedido.PAGO, pedidos.buscarPorId(id).orElseThrow().situacao());
            assertEquals(2, produtos.buscarPorId(produtoId).orElseThrow().getQuantidadeEmEstoque());
            assertThrows(PersistenciaException.class, () -> pedidos.finalizar(pedido));
            assertEquals(2, produtos.buscarPorId(produtoId).orElseThrow().getQuantidadeEmEstoque());
            assertThrows(PersistenciaException.class, () -> pedidos.excluir(id));
            assertThrows(PersistenciaException.class, () -> itens.excluir(itensGravados.get(0).id()));
        });
    }

    @Test
    void edicaoDoCatalogoPreservaBaixaDeEstoqueFeitaAposLeitura() throws Exception {
        comSchema(conexao -> {
            var produtos = new ProdutoDao(conexao);
            long produtoId = produtos.inserir(produto("P-CATALOGO", 5));
            var produtoEmEdicao = produtos.buscarPorId(produtoId).orElseThrow();
            var cliente = cliente("52998224725");
            new ClienteDao(conexao).inserir(cliente);

            var pedido = new Pedido("CATALOGO", cliente);
            pedido.adicionarItem(produtos.buscarPorId(produtoId).orElseThrow(), 2);
            pagar(pedido);
            new PedidoDao(conexao).finalizar(pedido);
            assertEquals(3, produtos.buscarPorId(produtoId).orElseThrow().getQuantidadeEmEstoque());

            produtoEmEdicao.setNome("Acessório atualizado");
            produtos.atualizar(produtoId, produtoEmEdicao);

            var salvo = produtos.buscarPorId(produtoId).orElseThrow();
            assertEquals("Acessório atualizado", salvo.getNome());
            assertEquals(3, salvo.getQuantidadeEmEstoque());
        });
    }

    @Test
    void ajusteDeEstoqueExigeSaldoAtualEProdutoAtivo() throws Exception {
        comSchema(conexao -> {
            var produtos = new ProdutoDao(conexao);
            long produtoId = produtos.inserir(produto("P-AJUSTE", 5));

            produtos.ajustarEstoque(produtoId, 5, 3);
            assertThrows(PersistenciaException.class, () -> produtos.ajustarEstoque(produtoId, 5, 8));
            assertThrows(IllegalArgumentException.class, () -> produtos.ajustarEstoque(produtoId, 3, -1));
            assertEquals(3, produtos.buscarPorId(produtoId).orElseThrow().getQuantidadeEmEstoque());

            produtos.ajustarEstoque(produtoId, 3, 8);
            assertEquals(8, produtos.buscarPorId(produtoId).orElseThrow().getQuantidadeEmEstoque());
            produtos.excluir(produtoId);
            assertThrows(PersistenciaException.class, () -> produtos.ajustarEstoque(produtoId, 8, 10));
        });
    }

    @Test
    void desfazPedidoItensEPrimeiraBaixaQuandoOutroItemNaoTemEstoque() throws Exception {
        comSchema(conexao -> {
            var produtos = new ProdutoDao(conexao);
            var clientes = new ClienteDao(conexao);
            var pedidos = new PedidoDao(conexao);
            var teclado = produto("P-01-TECLADO", 5);
            long tecladoId = produtos.inserir(teclado);
            long mouseId = produtos.inserir(produto("P-02-MOUSE", 1));
            var cliente = cliente("52998224725");
            clientes.inserir(cliente);
            var pedido = new Pedido("ROLLBACK", cliente);
            pedido.adicionarItem(teclado, 2);
            pedido.adicionarItem(produto("P-02-MOUSE", 5), 3);
            pagar(pedido);

            assertTrue(assertThrows(PersistenciaException.class, () -> pedidos.finalizar(pedido))
                    .getMessage().contains("P-02-MOUSE"));
            assertEquals(5, produtos.buscarPorId(tecladoId).orElseThrow().getQuantidadeEmEstoque());
            assertEquals(1, produtos.buscarPorId(mouseId).orElseThrow().getQuantidadeEmEstoque());
            try (var banco = conexao.abrir(); var comando = banco.createStatement();
                 var resultado = comando.executeQuery(
                         "SELECT (SELECT count(*) FROM pedidos), (SELECT count(*) FROM itens_pedido)")) {
                assertTrue(resultado.next());
                assertEquals(0, resultado.getInt(1));
                assertEquals(0, resultado.getInt(2));
            }
        });
    }

    @Test
    void restauraRascunhoEItensOriginaisQuandoOSegundoItemFalha() throws Exception {
        comSchema(conexao -> {
            var produtos = new ProdutoDao(conexao);
            var clientes = new ClienteDao(conexao);
            var pedidos = new PedidoDao(conexao);
            var itens = new ItemPedidoDao(conexao);
            var teclado = produto("P-CADASTRADO", 5);
            long produtoId = produtos.inserir(teclado);
            var cliente = cliente("52998224725");
            clientes.inserir(cliente);
            var pedido = new Pedido("RASCUNHO", cliente);
            pedido.adicionarItem(teclado, 2);
            long id = pedidos.inserir(pedido);
            var itensOriginais = itens.listarPorPedido(id);
            pedido.adicionarItem(produto("P-SEM-CADASTRO", 5), 1);
            pagar(pedido);

            assertThrows(PersistenciaException.class, () -> pedidos.finalizar(pedido));
            assertEquals(SituacaoPedido.ABERTO, pedidos.buscarPorId(id).orElseThrow().situacao());
            assertEquals(itensOriginais, itens.listarPorPedido(id));
            assertEquals(5, produtos.buscarPorId(produtoId).orElseThrow().getQuantidadeEmEstoque());
        });
    }

    @Test
    void migraChavesEstrangeirasSemPerderRegistros() throws Exception {
        comSchema(conexao -> {
            try (var banco = conexao.abrir(); var comando = banco.createStatement()) {
                comando.execute("""
                        ALTER TABLE itens_pedido DROP CONSTRAINT itens_pedido_pedido_id_fkey,
                          ADD CONSTRAINT itens_pedido_pedido_id_fkey FOREIGN KEY (pedido_id) REFERENCES pedidos(id)
                        """);
            }
            var produto = produto("P-MIGRACAO", 5);
            new ProdutoDao(conexao).inserir(produto);
            var cliente = cliente("52998224725");
            new ClienteDao(conexao).inserir(cliente);
            var pedido = new Pedido("MIGRACAO", cliente);
            pedido.adicionarItem(produto, 1);
            var pedidos = new PedidoDao(conexao);
            var itens = new ItemPedidoDao(conexao);
            long id = pedidos.inserir(pedido);
            var itensAntes = itens.listarPorPedido(id);

            assertThrows(PersistenciaException.class, () -> pedidos.excluir(id));
            executarSql(conexao, "/migracao-a13.sql");
            assertEquals(itensAntes, itens.listarPorPedido(id));
            pedidos.excluir(id);
            assertTrue(itens.listarPorPedido(id).isEmpty());
        });
    }

    private void comSchema(CenarioJdbc cenario) throws Exception {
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
                executarSql(conexao, "/schema.sql");
                cenario.executar(conexao);
            } finally {
                comando.execute("DROP SCHEMA " + schema + " CASCADE");
            }
        }
    }

    private static Produto produto(String codigo, int estoque) {
        return new Produto(codigo, "Acessório", new BigDecimal("30.00"), estoque);
    }

    private static Cliente cliente(String cpf) {
        return new Cliente("Ana", cpf, "ana@example.com", "11999999999", "Rua A");
    }

    private static void pagar(Pedido pedido) throws Exception {
        pedido.pagar(new Pix(pedido.calcularValorTotal(), "pagamento@example.com", TipoChavePix.EMAIL));
    }

    @FunctionalInterface
    private interface CenarioJdbc {
        void executar(ConexaoJdbc conexao) throws Exception;
    }

    private void executarSql(ConexaoJdbc conexao, String recurso) throws Exception {
        try (var arquivo = Objects.requireNonNull(getClass().getResourceAsStream(recurso));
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
