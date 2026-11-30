package com.vex.ecommerce;

import com.vex.ecommerce.excecao.ECommerceException;
import com.vex.ecommerce.excecao.CadastroDuplicadoException;
import com.vex.ecommerce.excecao.ClienteNaoEncontradoException;
import com.vex.ecommerce.excecao.EstoqueInsuficienteException;
import com.vex.ecommerce.excecao.PagamentoRecusadoException;
import com.vex.ecommerce.excecao.PedidoInvalidoException;
import com.vex.ecommerce.modelo.Cliente;
import com.vex.ecommerce.modelo.Pedido;
import com.vex.ecommerce.modelo.Produto;
import com.vex.ecommerce.modelo.SituacaoPedido;
import com.vex.ecommerce.modelo.pagamento.Boleto;
import com.vex.ecommerce.modelo.pagamento.CartaoCredito;
import com.vex.ecommerce.modelo.pagamento.FormaPagamento;
import com.vex.ecommerce.modelo.pagamento.Pix;
import com.vex.ecommerce.modelo.pagamento.ProcessadorPagamento;
import com.vex.ecommerce.modelo.pagamento.TipoChavePix;
import com.vex.ecommerce.modelo.pagamento.ValeCompras;
import com.vex.ecommerce.servico.Cadastro;
import com.vex.ecommerce.util.PedidoUtils; // Se tiver a classe da Aula 03

import java.math.BigDecimal;
import java.time.LocalDate;

public class Aplicacao {

    public static void main(String[] args) {
        try {
            executar(args);
        } catch (ECommerceException | IllegalArgumentException | IllegalStateException erro) {
            System.err.println("Não foi possível concluir a operação. " + erro.getMessage());
            System.exit(1);
        }
    }

    private static void executar(String[] args) throws ECommerceException {
        if (args.length == 1 && "--verificar-a07".equals(args[0])) {
            verificarRelacionamentos();
            return;
        }
        if (args.length == 1 && "--verificar-a08".equals(args[0])) {
            verificarPagamentos();
            return;
        }
        if (args.length == 1 && "--verificar-a09".equals(args[0])) {
            verificarExcecoes();
            return;
        }

        System.out.println("=== TESTE DO MODELO DE DOMÍNIO (AULA 04) ===\n");

        // 1. Criando produtos
        Produto teclado = new Produto(
                "TEC-001", "Teclado Mecânico RGB", new BigDecimal("150.00"), 10);
        Produto monitor = new Produto(
                "MON-002", "Monitor 24\"", new BigDecimal("899.90"), 5);

        // 2. Criando cliente
        Cliente cliente = new Cliente(
                "Maria Silva", 
                "529.982.247-25",
                "maria@email.com", 
                "(16) 99999-8888", 
                "Rua das Flores, 123 - São Carlos/SP"
        );

        // 3. Criando pedido (usando PedidoUtils se disponível, ou uma String manual)
        String numeroPedido = PedidoUtils.gerarNumeroDoPedido(); // ou "PED-2026-001"
        Pedido pedido = new Pedido(numeroPedido, cliente);

        // 4. Criando itens e adicionando ao pedido
        pedido.adicionarItem(teclado, 2);
        pedido.adicionarItem(monitor, 1);

        // 5. Imprimindo o pedido completo (chama o toString do Pedido)
        System.out.println(pedido);

        // 6. Verificando o abatimento de estoque
        System.out.println("\n--- Estoque Atualizado após a compra ---");
        System.out.println(teclado);
        System.out.println(monitor);
    }

    private static void verificarPagamentos() throws ECommerceException {
        BigDecimal valor = new BigDecimal("150.00");
        Cliente cliente = new Cliente("Cliente de teste", "529.982.247-25", "cliente@example.com", "11999998888", "Rua A");
        Boleto boleto = new Boleto(valor, "123", LocalDate.now().plusDays(3));
        CartaoCredito cartao = new CartaoCredito(valor, "**** 1234", "Visa", 3);
        ValeCompras vale = new ValeCompras(valor, new BigDecimal("200.00"));
        CenarioPagamento[] cenarios = {
                new CenarioPagamento(new Pix(valor, "cliente@example.com", TipoChavePix.EMAIL), true),
                new CenarioPagamento(boleto, false),
                new CenarioPagamento(cartao, true),
                new CenarioPagamento(vale, true)
        };

        for (CenarioPagamento cenario : cenarios) {
            ProcessadorPagamento forma = cenario.forma();
            Pedido pedido = pedidoComUmItem(cliente, valor);
            if (cenario.aprovado()) {
                conferir(forma.getDescricao() + " aprovado", pedido.pagar(forma)
                        && pedido.getSituacao() == SituacaoPedido.PAGO && forma.getComprovante() != null);
            } else {
                esperarExcecao(forma.getDescricao() + " ainda não aprovado", PagamentoRecusadoException.class,
                        () -> pedido.pagar(forma));
                conferir("pedido aberto e sem comprovante",
                        pedido.getSituacao() == SituacaoPedido.ABERTO && forma.getComprovante() == null);
            }
        }
        conferir("cartão inclui a bandeira no comprovante", cartao.getComprovante().contains("Visa"));
        conferir("vale-compras desconta o valor uma vez", vale.processar(valor)
                && vale.getSaldo().compareTo(new BigDecimal("50.00")) == 0);
        conferir("vale-compras recusa saldo insuficiente",
                !new ValeCompras(valor, BigDecimal.ZERO).processar(valor));
        boleto.compensar();
        conferir("boleto compensado pode ser aprovado", pedidoComUmItem(cliente, valor).pagar(boleto));

        Pedido aberto = pedidoComUmItem(cliente, valor);
        esperarExcecao("cartão com 15 parcelas", IllegalArgumentException.class,
                () -> new CartaoCredito(valor, "**** 1234", "Visa", 15));
        esperarExcecao("pedido vazio", PedidoInvalidoException.class,
                () -> new Pedido("VAZIO", cliente).pagar(new Pix(valor, "cliente@example.com", TipoChavePix.EMAIL)));
        esperarExcecao("processador nulo", IllegalArgumentException.class, () -> aberto.pagar(null));
        conferir("primeiro pagamento aprovado", aberto.pagar(new Pix(valor, "cliente@example.com", TipoChavePix.EMAIL)));
        esperarExcecao("pedido já pago", PedidoInvalidoException.class,
                () -> aberto.pagar(new Pix(valor, "cliente@example.com", TipoChavePix.EMAIL)));
    }

    private record CenarioPagamento(ProcessadorPagamento forma, boolean aprovado) {}

    private static Pedido pedidoComUmItem(Cliente cliente, BigDecimal preco) throws ECommerceException {
        Pedido pedido = new Pedido(PedidoUtils.gerarNumeroDoPedido(), cliente);
        pedido.adicionarItem(new Produto("TEC-001", "Teclado", preco, 1));
        return pedido;
    }

    private static void verificarRelacionamentos() throws ECommerceException {
        Cliente cliente = new Cliente(
                "Cliente de teste", "529.982.247-25", "cliente@example.com", "11999998888", "Rua A");
        Produto produto = new Produto("A07-001", "Teclado", new BigDecimal("100.00"), 4);
        Pedido pedido = new Pedido("PED-A07", cliente);

        esperarExcecao("pedido sem cliente", IllegalArgumentException.class, () -> new Pedido("SEM-CLIENTE", null));
        esperarExcecao("produto nulo", IllegalArgumentException.class, () -> pedido.adicionarItem(null, 1));
        esperarExcecao("quantidade zero", IllegalArgumentException.class, () -> pedido.adicionarItem(produto, 0));
        esperarExcecao("quantidade negativa", IllegalArgumentException.class, () -> pedido.adicionarItem(produto, -1));
        esperarExcecao("estoque insuficiente", EstoqueInsuficienteException.class, () -> pedido.adicionarItem(produto, 5));
        esperarExcecao("pagamento de pedido vazio", PedidoInvalidoException.class, () -> pedido.pagarCom(
                new Pix(new BigDecimal("100.00"), "cliente@example.com", TipoChavePix.EMAIL)));
        conferir("falhas preservam itens, estoque e pagamento",
                pedido.getItens().isEmpty() && produto.getQuantidadeEmEstoque() == 4
                        && pedido.getFormaPagamento() == null);

        pedido.adicionarItem(produto, 1);
        produto.setPreco(new BigDecimal("120.00"));
        pedido.adicionarItem(produto, 2);
        esperarExcecao("lista de itens protegida", UnsupportedOperationException.class, () -> pedido.getItens().clear());
        conferir("produto repetido tem linhas separadas e preços praticados",
                pedido.getItens().size() == 2
                        && pedido.getItens().get(0).getPrecoPraticado().compareTo(new BigDecimal("100.00")) == 0
                        && pedido.getItens().get(1).getPrecoPraticado().compareTo(new BigDecimal("120.00")) == 0
                        && pedido.calcularValorTotal().compareTo(new BigDecimal("340.00")) == 0
                        && produto.getQuantidadeEmEstoque() == 1);

        esperarExcecao("pagamento nulo", IllegalArgumentException.class, () -> pedido.pagarCom(null));
        esperarExcecao("pagamento com valor divergente", IllegalArgumentException.class, () -> pedido.pagarCom(
                new Pix(new BigDecimal("339.00"), "cliente@example.com", TipoChavePix.EMAIL)));
        FormaPagamento recusado = new FormaPagamento(new BigDecimal("340.00")) {
            @Override
            public boolean processar() {
                return false;
            }
        };
        esperarExcecao("pagamento recusado", PagamentoRecusadoException.class, () -> pedido.pagarCom(recusado));
        conferir("pagamento recusado mantém pedido aberto e estoque intacto",
                pedido.getFormaPagamento() == null && produto.getQuantidadeEmEstoque() == 1);
        FormaPagamento pagamento = new Pix(new BigDecimal("340.0"), "cliente@example.com", TipoChavePix.EMAIL);
        conferir("pagamento aprovado e vinculado", pedido.pagarCom(pagamento) && pedido.getFormaPagamento() == pagamento);
        esperarExcecao("segundo pagamento", PedidoInvalidoException.class, () -> pedido.pagarCom(pagamento));
        esperarExcecao("alteração de pedido pago", PedidoInvalidoException.class, () -> pedido.adicionarItem(produto, 1));
        Pedido outroPedido = new Pedido("OUTRO-PED-A07", cliente);
        Produto outroProduto = new Produto("A07-002", "Monitor", new BigDecimal("340.00"), 1);
        outroPedido.adicionarItem(outroProduto, 1);
        esperarExcecao("reutilização de pagamento efetivado", PedidoInvalidoException.class,
                () -> outroPedido.pagarCom(pagamento));
    }

    private static void conferir(String cenario, boolean resultado) {
        if (!resultado) {
            throw new AssertionError("Falhou: " + cenario);
        }
        System.out.println("OK: " + cenario);
    }

    @FunctionalInterface
    private interface Acao {
        void executar() throws ECommerceException;
    }

    private static <E extends Exception> E esperarExcecao(String cenario, Class<E> tipo, Acao acao)
            throws ECommerceException {
        try {
            acao.executar();
        } catch (ECommerceException | RuntimeException erro) {
            if (!tipo.isInstance(erro)) {
                throw erro;
            }
            System.out.println("OK: " + cenario + " (" + erro.getClass().getSimpleName() + ") — " + erro.getMessage());
            return tipo.cast(erro);
        }
        throw new AssertionError("Exceção esperada: " + cenario);
    }

    private static void verificarExcecoes() throws ECommerceException {
        BigDecimal valor = new BigDecimal("150.00");
        Cadastro cadastro = new Cadastro();
        Produto produto = new Produto("A09-001", "Teclado", valor, 3);
        Cliente cliente = new Cliente("Cliente de teste", "529.982.247-25", "cliente@example.com", "11999998888", "Rua A");

        esperarExcecao("produto sem nome", IllegalArgumentException.class,
                () -> new Produto("NOME", " ", valor, 3));
        esperarExcecao("preço negativo", IllegalArgumentException.class,
                () -> new Produto("NEGATIVO", "Teclado", valor.negate(), 3));
        esperarExcecao("preço zero", IllegalArgumentException.class,
                () -> new Produto("ZERO", "Teclado", BigDecimal.ZERO, 3));
        esperarExcecao("preço nulo", IllegalArgumentException.class,
                () -> new Produto("NULO", "Teclado", null, 3));
        esperarExcecao("estoque negativo", IllegalArgumentException.class,
                () -> new Produto("ESTOQUE", "Teclado", valor, -1));
        esperarExcecao("cliente sem nome", IllegalArgumentException.class,
                () -> new Cliente(" ", "52998224725", "cliente@example.com", "11999998888", "Rua A"));
        esperarExcecao("cliente com e-mail malformado", IllegalArgumentException.class,
                () -> new Cliente("Cliente", "52998224725", "cliente@", "11999998888", "Rua A"));
        esperarExcecao("cliente com CPF inválido", IllegalArgumentException.class,
                () -> new Cliente("Cliente", "52998224726", "cliente@example.com", "11999998888", "Rua A"));

        cadastro.cadastrarProduto(produto);
        cadastro.cadastrarCliente(cliente);
        esperarExcecao("produto duplicado", CadastroDuplicadoException.class,
                () -> cadastro.cadastrarProduto(new Produto(produto.getCodigo(), "Outro", valor, 1)));
        esperarExcecao("CPF duplicado com formatação diferente", CadastroDuplicadoException.class,
                () -> cadastro.cadastrarCliente(new Cliente("Outro", "52998224725", "outro@example.com",
                        "11999998888", "Rua B")));
        esperarExcecao("cliente não encontrado", ClienteNaoEncontradoException.class,
                () -> cadastro.buscarCliente("111.444.777-35"));
        conferir("o cadastro preserva o cliente original", cadastro.buscarCliente("52998224725") == cliente);

        Pedido pedido = new Pedido("PED-A09", cadastro.buscarCliente("52998224725"));
        EstoqueInsuficienteException falta = esperarExcecao("50 unidades para estoque de 3",
                EstoqueInsuficienteException.class, () -> pedido.adicionarItem(produto, 50));
        conferir("a falta de estoque informa os dados e preserva o pedido",
                falta.getCodigoProduto().equals(produto.getCodigo()) && falta.getQuantidadeSolicitada() == 50
                        && falta.getQuantidadeDisponivel() == 3 && pedido.getItens().isEmpty()
                        && produto.getQuantidadeEmEstoque() == 3);
        pedido.adicionarItem(produto);

        CartaoCredito cartaoRecusado = new CartaoCredito(valor, "**** 1234", "Visa", 3, new BigDecimal("100.00"));
        PagamentoRecusadoException recusa = esperarExcecao("cartão sem limite", PagamentoRecusadoException.class,
                () -> pedido.pagar(cartaoRecusado));
        conferir("a recusa preserva o estado e o estoque",
                recusa.getNumeroPedido().equals(pedido.getNumero()) && recusa.getValor().compareTo(valor) == 0
                        && pedido.getSituacao() == SituacaoPedido.ABERTO && pedido.getFormaPagamento() == null
                        && cartaoRecusado.getComprovante() == null && produto.getQuantidadeEmEstoque() == 2);
        Pix pix = new Pix(valor, "cliente@example.com", TipoChavePix.EMAIL);
        conferir("cadastro, pedido e Pix válidos finalizam o fluxo", pedido.pagar(pix)
                && pedido.getSituacao() == SituacaoPedido.PAGO && pix.getComprovante() != null);
        esperarExcecao("pedido pago pela segunda vez", PedidoInvalidoException.class, () -> pedido.pagar(pix));
        conferir("a segunda tentativa preserva o pagamento original",
                pedido.getFormaPagamento() == pix && produto.getQuantidadeEmEstoque() == 2);
    }
}
