package com.vex.ecommerce.integracao;

import com.vex.ecommerce.excecao.CadastroDuplicadoException;
import com.vex.ecommerce.excecao.EstoqueInsuficienteException;
import com.vex.ecommerce.excecao.PagamentoRecusadoException;
import com.vex.ecommerce.excecao.PedidoInvalidoException;
import com.vex.ecommerce.modelo.SituacaoPedido;
import com.vex.ecommerce.modelo.pagamento.Pix;
import com.vex.ecommerce.modelo.pagamento.ProcessadorPagamento;
import com.vex.ecommerce.modelo.pagamento.TipoChavePix;
import com.vex.ecommerce.servico.ServicoCliente;
import com.vex.ecommerce.servico.ServicoPedido;
import com.vex.ecommerce.servico.ServicoProduto;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.NoSuchElementException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@EnabledIfEnvironmentVariable(named = "VEX_TEST_DB_URL", matches = "\\S+")
class PersistenciaJpaIT {
    private static final String SCHEMA = "vex_jpa_" + UUID.randomUUID().toString().replace("-", "");
    private static final String URL = System.getenv("VEX_TEST_DB_URL");
    private static final String USUARIO = System.getenv("VEX_TEST_DB_USUARIO");
    private static final String SENHA = System.getenv("VEX_TEST_DB_SENHA");
    private static final BigDecimal PRECO = new BigDecimal("30.907");

    private final ServicoProduto produtos;
    private final ServicoCliente clientes;
    private final ServicoPedido pedidos;
    private final JdbcTemplate banco;
    private final MockMvc http;

    @Autowired
    PersistenciaJpaIT(ServicoProduto produtos, ServicoCliente clientes, ServicoPedido pedidos,
                     JdbcTemplate banco, MockMvc http) {
        this.produtos = produtos;
        this.clientes = clientes;
        this.pedidos = pedidos;
        this.banco = banco;
        this.http = http;
    }

    @DynamicPropertySource
    static void configurarBanco(DynamicPropertyRegistry registro) throws SQLException {
        executarNoServidor("CREATE SCHEMA " + SCHEMA);
        registro.add("spring.datasource.url", () -> URL + (URL.contains("?") ? "&" : "?") + "currentSchema=" + SCHEMA);
        registro.add("spring.datasource.username", () -> USUARIO);
        registro.add("spring.datasource.password", () -> SENHA);
        registro.add("spring.sql.init.mode", () -> "always");
    }

    @BeforeEach
    void limparTabelas() {
        banco.execute("TRUNCATE itens_pedido, pedidos, clientes, produtos RESTART IDENTITY");
    }

    @AfterAll
    static void descartarSchema() throws SQLException {
        executarNoServidor("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
    }

    private static void executarNoServidor(String sql) throws SQLException {
        try (var conexao = DriverManager.getConnection(URL, USUARIO, SENHA);
             var comando = conexao.createStatement()) {
            comando.execute(sql);
        }
    }

    @Test
    void checkoutReverteRecusaEReenvioDaCompraNaoDuplicaBaixa() throws Exception {
        long produto = produto("CHECKOUT-1", 2);
        long cliente = cliente("529.982.247-25");
        String rota = "/api/pedidos/checkout/4577d603-ee88-40a1-87fb-b427cd138790";
        String compra = """
                {"clienteId":%d,"endereco":{"linha":"Rua do Teste, 10","cep":"13560-001"},
                 "metodo":"PIX","resultado":"APROVADO",
                 "itens":[{"produtoId":%d,"quantidade":2,"precoEsperado":"30.907"}]}
                """.formatted(cliente, produto);
        http.perform(put(rota).contentType(MediaType.APPLICATION_JSON)
                        .content(compra.replace("APROVADO", "RECUSADO")))
                .andExpect(status().isConflict());
        assertEquals(2, estoque(produto));
        http.perform(get("/api/pedidos")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        http.perform(put(rota).contentType(MediaType.APPLICATION_JSON)
                        .content(compra.replace("30.907", "30.90"))).andExpect(status().isConflict());
        assertEquals(2, estoque(produto));
        http.perform(put(rota).contentType(MediaType.APPLICATION_JSON).content(compra))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.comprovante").isString())
                .andExpect(jsonPath("$.endereco.linha").value("Rua do Teste, 10"))
                .andExpect(jsonPath("$.total").value(61.814));
        http.perform(put(rota).contentType(MediaType.APPLICATION_JSON).content(compra))
                .andExpect(status().isOk()).andExpect(jsonPath("$.situacao").value("PAGO"));
        assertEquals(0, estoque(produto));
        http.perform(put(rota).contentType(MediaType.APPLICATION_JSON)
                        .content(compra.replace("Rua do Teste", "Rua Diferente"))).andExpect(status().isConflict());

        long id = pedidos.listar().get(0).getId();
        String situacao = "/api/pedidos/" + id + "/situacao";
        http.perform(put(situacao).contentType(MediaType.APPLICATION_JSON).content("{\"situacao\":\"ENTREGUE\"}"))
                .andExpect(status().isConflict());
        http.perform(put(situacao).contentType(MediaType.APPLICATION_JSON).content("{\"situacao\":\"ENVIADO\"}"))
                .andExpect(status().isOk());
        http.perform(put(situacao).contentType(MediaType.APPLICATION_JSON).content("{\"situacao\":\"ENTREGUE\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.historico[3].situacao").value("ENTREGUE"));
        http.perform(put(situacao).contentType(MediaType.APPLICATION_JSON).content("{\"situacao\":\"PAGO\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void cancelarCheckoutPendentePreservaSaldo() throws Exception {
        long produto = produto("CHECKOUT-2", 4);
        long cliente = cliente("529.982.247-25");
        String rota = "/api/pedidos/checkout/c57a577a-01f0-41be-b9ab-9a7eb6a2e806";
        http.perform(put(rota).contentType(MediaType.APPLICATION_JSON).content("""
                {"clienteId":%d,"endereco":{"linha":"Rua do Teste, 15","cep":"13560001"},
                 "metodo":"BOLETO","resultado":"PENDENTE",
                 "itens":[{"produtoId":%d,"quantidade":1,"precoEsperado":"30.907"}]}
                """.formatted(cliente, produto))).andExpect(status().isCreated())
                .andExpect(jsonPath("$.situacao").value("ABERTO"));
        assertEquals(4, estoque(produto));
        long id = pedidos.listar().get(0).getId();
        http.perform(put("/api/pedidos/" + id + "/situacao").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"situacao\":\"CANCELADO\"}")).andExpect(status().isOk());
        http.perform(get(rota)).andExpect(status().isOk())
                .andExpect(jsonPath("$.historico[1].situacao").value("CANCELADO"));
        assertEquals(4, estoque(produto));
    }

    @Test
    void apiPersisteCategoriaCepERejeitaAjusteDeEstoqueDesatualizadoAtomicamente() throws Exception {
        http.perform(post("/api/produtos").contentType(MediaType.APPLICATION_JSON).content("""
                {"codigo":"CAT-1","nome":"Teclado","categoria":"Acessórios","preco":19.995,"estoque":5}
                """)).andExpect(status().isCreated()).andExpect(jsonPath("$.categoria").value("Acessórios"))
                .andExpect(jsonPath("$.precoExato").value("19.995"));
        http.perform(put("/api/produtos/1").contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"Outro","categoria":"Cabos","preco":24.90,"estoqueEsperado":4,"estoque":2}
                """)).andExpect(status().isConflict());
        http.perform(get("/api/produtos/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Teclado")).andExpect(jsonPath("$.estoque").value(5));
        http.perform(put("/api/produtos/1").contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"Teclado 2","categoria":"Cabos","preco":24.90,"estoqueEsperado":5,"estoque":2}
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.estoque").value(2));

        http.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"Ana Costa","cpf":"529.982.247-25","email":"ana@example.com",
                 "telefone":"16999999999","endereco":"Rua Um, 45","cep":"13560-001"}
                """)).andExpect(status().isCreated()).andExpect(jsonPath("$.cep").value("13560001"));
        http.perform(put("/api/clientes/1").contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"Ana Costa","email":"ana@example.com","telefone":"16999999999",
                 "endereco":"Rua Dois, 40","cep":"10"}
                """)).andExpect(status().isBadRequest());
        http.perform(get("/api/clientes/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.endereco").value("Rua Um, 45"));
    }

    @Test
    void apiValidaEntradaEProtegeEstoqueEIdentificadores() throws Exception {
        String cadastro = """
                {"codigo":"HTTP","nome":"Mouse","preco":30.907,"estoque":5}
                """;
        http.perform(post("/api/produtos").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campos.codigo").exists());
        http.perform(post("/api/produtos").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erro").value("FORMATO_INVALIDO"));
        http.perform(post("/api/produtos").contentType(MediaType.APPLICATION_JSON)
                        .content(cadastro.replace(":5", ":5.9")))
                .andExpect(status().isBadRequest());
        http.perform(post("/api/produtos").contentType(MediaType.APPLICATION_JSON).content(cadastro))
                .andExpect(status().isCreated()).andExpect(header().string("Location", "http://localhost/api/produtos/1"))
                .andExpect(jsonPath("$.preco").value(30.907));
        http.perform(post("/api/produtos").contentType(MediaType.APPLICATION_JSON).content(cadastro))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.caminho").value("/api/produtos"));
        http.perform(put("/api/produtos/1/estoque").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estoqueEsperado\":2,\"estoque\":3}"))
                .andExpect(status().isConflict());
        http.perform(get("/api/produtos")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estoque").value(5));
        http.perform(delete("/api/produtos/1")).andExpect(status().isNoContent());
        http.perform(get("/api/produtos/1")).andExpect(status().isNotFound());
        http.perform(get("/api/produtos/0")).andExpect(status().isBadRequest());
    }

    @Test
    void apiMantemEstoqueEPrecoAposRecusaEPersisteComprovanteAposAprovacao() throws Exception {
        long produto = produto("HTTP-PG", 5);
        http.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content("""
                {"nome":"Ana Costa","cpf":"529.982.247-25","email":"ana@example.com",
                 "telefone":"16999999999","endereco":"Rua Um, 45"}
                """)).andExpect(status().isCreated()).andExpect(jsonPath("$.cpf").value("52998224725"));
        http.perform(post("/api/pedidos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numero\":\"HTTP-1\",\"clienteId\":1}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.situacao").value("ABERTO"));
        http.perform(post("/api/pedidos/1/itens").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"produtoId\":" + produto + ",\"quantidade\":2}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.subtotal").value(61.814));
        produtos.atualizar(produto, "Mouse", "Sem fio", BigDecimal.TEN);
        http.perform(put("/api/pedidos/1/itens/1").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantidade\":3}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.subtotal").value(92.721));
        http.perform(post("/api/pedidos/1/pagamentos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"metodo\":\"PIX\",\"resultado\":\"RECUSADO\"}"))
                .andExpect(status().isConflict());
        assertEquals(5, estoque(produto));
        http.perform(get("/api/pedidos/1")).andExpect(jsonPath("$.situacao").value("ABERTO"));
        String aprovado = "{\"metodo\":\"PIX\",\"resultado\":\"APROVADO\"}";
        http.perform(post("/api/pedidos/1/pagamentos").contentType(MediaType.APPLICATION_JSON).content(aprovado))
                .andExpect(status().isOk()).andExpect(jsonPath("$.situacao").value("PAGO"));
        assertEquals(2, estoque(produto));
        http.perform(get("/api/pedidos")).andExpect(status().isOk()).andExpect(jsonPath("$[0].comprovante").isString())
                .andExpect(jsonPath("$[0].metodoPagamento").value("PIX")).andExpect(jsonPath("$[0].total").value(92.721));
        http.perform(post("/api/pedidos/1/pagamentos").contentType(MediaType.APPLICATION_JSON).content(aprovado))
                .andExpect(status().isConflict());
        assertEquals(2, estoque(produto));
        http.perform(delete("/api/clientes/1")).andExpect(status().isConflict());
    }

    @Test
    void mapeiaRascunhoEPrecoHistoricoSemBaixarEstoque() throws Exception {
        long produto = produto("P-HISTORICO", 5);
        long cliente = cliente("529.982.247-25");
        long pedido = pedidos.cadastrar("HISTORICO", cliente);
        long item = pedidos.adicionarItem(pedido, produto, 2);

        produtos.atualizar(produto, "Mouse", "Sem fio", BigDecimal.TEN);
        var leitura = pedidos.buscar(pedido).orElseThrow();

        assertEquals(SituacaoPedido.ABERTO, leitura.getSituacao());
        assertEquals("52998224725", leitura.getCliente().getCpf());
        assertEquals(produto, leitura.getItens().get(0).getProduto().getId());
        assertEquals(0, PRECO.compareTo(pedidos.buscarItem(pedido, item).orElseThrow().getPrecoPraticado()));
        assertEquals(5, estoque(produto));
        assertThrows(CadastroDuplicadoException.class, () -> produto("P-HISTORICO", 1));
        assertThrows(CadastroDuplicadoException.class, () -> cliente("52998224725"));
        assertThrows(CadastroDuplicadoException.class, () -> pedidos.cadastrar("HISTORICO", cliente));
    }

    @Test
    void aplicaRestricaoDeClienteCascataEExclusaoLogica() throws Exception {
        long cliente = cliente("52998224725");
        long clienteNovo = cliente("11144477735");
        long produto = produto("P-CRUD", 5);
        long pedido = pedidos.cadastrar("CRUD", cliente);
        long item = pedidos.adicionarItem(pedido, produto, 2);

        clientes.atualizar(cliente, "Ana", "ana.novo@example.com", "11999999999", "Rua B");
        assertEquals("ana.novo@example.com", clientes.buscar(cliente).orElseThrow().getEmail());
        assertThrows(IllegalStateException.class, () -> clientes.excluir(cliente));
        pedidos.alterarCliente(pedido, clienteNovo);
        clientes.excluir(cliente);
        assertTrue(clientes.buscar(cliente).isEmpty());

        pedidos.alterarQuantidade(pedido, item, 3);
        assertEquals(3, pedidos.buscarItem(pedido, item).orElseThrow().getQuantidade());
        pedidos.removerItem(pedido, item);
        assertTrue(pedidos.buscarItem(pedido, item).isEmpty());
        long outroItem = pedidos.adicionarItem(pedido, produto, 1);
        produtos.excluir(produto);
        assertTrue(produtos.buscar(produto).isEmpty());
        assertEquals(produto, pedidos.buscarItem(pedido, outroItem).orElseThrow().getProduto().getId());
        assertThrows(NoSuchElementException.class, () -> pedidos.adicionarItem(pedido, produto, 1));

        pedidos.excluir(pedido);
        assertTrue(pedidos.buscar(pedido).isEmpty());
        assertTrue(pedidos.buscarItem(pedido, outroItem).isEmpty());
    }

    @Test
    void finalizaRascunhoUmaVezEPreservaHistoricoPago() throws Exception {
        long produto = produto("P-PAGO", 5);
        long cliente = cliente("52998224725");
        long pedido = pedidos.cadastrar("PAGO", cliente);
        long item = pedidos.adicionarItem(pedido, produto, 2);
        pedidos.adicionarItem(pedido, produto, 1);
        pedidos.finalizarPedido(pedido, pix(pedido));

        assertEquals(SituacaoPedido.PAGO, pedidos.buscar(pedido).orElseThrow().getSituacao());
        assertEquals(2, estoque(produto));
        assertThrows(PedidoInvalidoException.class, () -> pedidos.finalizarPedido(pedido, pix(pedido)));
        assertThrows(PedidoInvalidoException.class, () -> pedidos.excluir(pedido));
        assertThrows(PedidoInvalidoException.class, () -> pedidos.removerItem(pedido, item));
        assertEquals(2, estoque(produto));
    }

    @Test
    void revertePrimeiraBaixaSeOutroProdutoNaoTemEstoque() throws Exception {
        long primeiro = produto("P-PRIMEIRO", 5);
        long segundo = produto("P-SEGUNDO", 5);
        long pedido = pedidos.cadastrar("ROLLBACK", cliente("52998224725"));
        pedidos.adicionarItem(pedido, primeiro, 2);
        pedidos.adicionarItem(pedido, segundo, 3);
        produtos.ajustarEstoque(segundo, 5, 1);

        assertThrows(EstoqueInsuficienteException.class, () -> pedidos.finalizarPedido(pedido, pix(pedido)));
        assertEquals(5, estoque(primeiro));
        assertEquals(1, estoque(segundo));
        var rascunho = pedidos.buscar(pedido).orElseThrow();
        assertEquals(SituacaoPedido.ABERTO, rascunho.getSituacao());
        assertEquals(2, rascunho.getItens().size());
    }

    @Test
    void pagamentoRecusadoReverteBaixaEPermiteNovaTentativa() throws Exception {
        long produto = produto("P-RECUSA", 5);
        long pedido = pedidos.cadastrar("RECUSA", cliente("52998224725"));
        pedidos.adicionarItem(pedido, produto, 2);
        var recusado = mock(ProcessadorPagamento.class);
        when(recusado.processar(any(BigDecimal.class))).thenReturn(false);

        assertThrows(PagamentoRecusadoException.class, () -> pedidos.finalizarPedido(pedido, recusado));
        assertEquals(5, estoque(produto));
        assertEquals(SituacaoPedido.ABERTO, pedidos.buscar(pedido).orElseThrow().getSituacao());
        pedidos.finalizarPedido(pedido, pix(pedido));
        assertEquals(3, estoque(produto));
    }

    @Test
    void edicaoDoCatalogoPreservaBaixaPosteriorALeitura() throws Exception {
        long produto = produto("P-CATALOGO", 5);
        var dados = produtos.buscar(produto).orElseThrow();
        long pedido = pedidos.cadastrar("CATALOGO", cliente("52998224725"));
        pedidos.adicionarItem(pedido, produto, 2);
        pedidos.finalizarPedido(pedido, pix(pedido));

        produtos.atualizar(produto, "Acessório atualizado", dados.getDescricao(), dados.getPreco());
        assertEquals("Acessório atualizado", produtos.buscar(produto).orElseThrow().getNome());
        assertEquals(3, estoque(produto));
    }

    @Test
    void recusaAjusteComSaldoAntigoOuProdutoInativo() throws Exception {
        long produto = produto("P-AJUSTE", 5);
        produtos.ajustarEstoque(produto, 5, 3);
        assertThrows(IllegalStateException.class, () -> produtos.ajustarEstoque(produto, 5, 8));
        assertThrows(IllegalArgumentException.class, () -> produtos.ajustarEstoque(produto, 3, -1));
        assertEquals(3, estoque(produto));
        produtos.excluir(produto);
        assertThrows(NoSuchElementException.class, () -> produtos.ajustarEstoque(produto, 3, 8));
    }

    @Test
    void recuperaPedidoPagoGravadoComOSchemaAnterior() throws Exception {
        long cliente = cliente("52998224725");
        long produto = produto("P-ANTIGO", 5);
        long pedido = banco.queryForObject("""
                INSERT INTO pedidos (numero, cliente_id, criado_em, situacao)
                VALUES ('ANTIGO', ?, CURRENT_TIMESTAMP, 'PAGO') RETURNING id
                """, Long.class, cliente);
        banco.update("INSERT INTO itens_pedido (pedido_id, produto_id, quantidade, preco_praticado) VALUES (?, ?, ?, ?)",
                pedido, produto, 2, PRECO);

        var leitura = pedidos.buscar(pedido).orElseThrow();
        assertEquals(SituacaoPedido.PAGO, leitura.getSituacao());
        assertEquals(0, PRECO.multiply(BigDecimal.valueOf(2)).compareTo(leitura.calcularValorTotal()));
        assertThrows(PedidoInvalidoException.class, () -> pedidos.excluir(pedido));
    }

    private long produto(String codigo, int estoque) throws CadastroDuplicadoException {
        return produtos.cadastrar(codigo, "Acessório", PRECO, estoque, "");
    }

    private long cliente(String cpf) throws CadastroDuplicadoException {
        return clientes.cadastrar("Ana", cpf, "ana@example.com", "11999999999", "Rua A");
    }

    private int estoque(long produto) {
        return produtos.buscar(produto).orElseThrow().getQuantidadeEmEstoque();
    }

    private Pix pix(long pedido) {
        return new Pix(pedidos.buscar(pedido).orElseThrow().calcularValorTotal(),
                "pagamento@example.com", TipoChavePix.EMAIL);
    }
}
