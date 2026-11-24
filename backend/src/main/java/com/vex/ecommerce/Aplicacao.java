package com.vex.ecommerce;

import com.vex.ecommerce.modelo.Cliente;
import com.vex.ecommerce.modelo.Pedido;
import com.vex.ecommerce.modelo.Produto;
import com.vex.ecommerce.modelo.pagamento.Boleto;
import com.vex.ecommerce.modelo.pagamento.CartaoCredito;
import com.vex.ecommerce.modelo.pagamento.FormaPagamento;
import com.vex.ecommerce.modelo.pagamento.Pix;
import com.vex.ecommerce.modelo.pagamento.TipoChavePix;
import com.vex.ecommerce.util.PedidoUtils; // Se tiver a classe da Aula 03

import java.math.BigDecimal;
import java.time.LocalDate;

public class Aplicacao {

    public static void main(String[] args) {
        if (args.length == 1 && "--verificar-a07".equals(args[0])) {
            verificarRelacionamentos();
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
                "123.456.789-00", 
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

        FormaPagamento[] pagamentos = {
                new Pix(new BigDecimal("150.00"), "cliente@email.com", TipoChavePix.EMAIL),
                new Boleto(
                        new BigDecimal("300.00"),
                        "00190500954014481606906809350314337370000000100",
                        LocalDate.now().plusDays(3)),
                new CartaoCredito(
                        new BigDecimal("899.90"), "**** 1234", "Visa", 3)
        };

        System.out.println("\n--- Formas de Pagamento ---");
        for (FormaPagamento pagamento : pagamentos) {
            System.out.println(pagamento.getResumo());
            System.out.println("Processado: " + pagamento.processar());
        }
    }

    private static void verificarRelacionamentos() {
        Cliente cliente = new Cliente(
                "Cliente de teste", "123.456.789-00", "cliente@example.com", "11999998888", "Rua A");
        Produto produto = new Produto("A07-001", "Teclado", new BigDecimal("100.00"), 4);
        Pedido pedido = new Pedido("PED-A07", cliente);

        esperarExcecao("pedido sem cliente", IllegalArgumentException.class, () -> new Pedido("SEM-CLIENTE", null));
        esperarExcecao("produto nulo", IllegalArgumentException.class, () -> pedido.adicionarItem(null, 1));
        esperarExcecao("quantidade zero", IllegalArgumentException.class, () -> pedido.adicionarItem(produto, 0));
        esperarExcecao("quantidade negativa", IllegalArgumentException.class, () -> pedido.adicionarItem(produto, -1));
        esperarExcecao("estoque insuficiente", IllegalStateException.class, () -> pedido.adicionarItem(produto, 5));
        esperarExcecao("pagamento de pedido vazio", IllegalStateException.class, () -> pedido.pagarCom(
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
        conferir("pagamento recusado mantém pedido aberto e estoque intacto",
                !pedido.pagarCom(recusado) && pedido.getFormaPagamento() == null
                        && produto.getQuantidadeEmEstoque() == 1);
        FormaPagamento pagamento = new Pix(new BigDecimal("340.0"), "cliente@example.com", TipoChavePix.EMAIL);
        conferir("pagamento aprovado e vinculado", pedido.pagarCom(pagamento) && pedido.getFormaPagamento() == pagamento);
        esperarExcecao("segundo pagamento", IllegalStateException.class, () -> pedido.pagarCom(pagamento));
        esperarExcecao("alteração de pedido pago", IllegalStateException.class, () -> pedido.adicionarItem(produto, 1));
        Pedido outroPedido = new Pedido("OUTRO-PED-A07", cliente);
        Produto outroProduto = new Produto("A07-002", "Monitor", new BigDecimal("340.00"), 1);
        outroPedido.adicionarItem(outroProduto, 1);
        esperarExcecao("reutilização de pagamento efetivado", IllegalStateException.class,
                () -> outroPedido.pagarCom(pagamento));
    }

    private static void conferir(String cenario, boolean resultado) {
        if (!resultado) {
            throw new AssertionError("Falhou: " + cenario);
        }
        System.out.println("OK: " + cenario);
    }

    private static void esperarExcecao(String cenario, Class<? extends RuntimeException> tipo, Runnable acao) {
        try {
            acao.run();
        } catch (RuntimeException erro) {
            if (!tipo.isInstance(erro)) {
                throw erro;
            }
            System.out.println("OK: " + cenario + " (" + erro.getClass().getSimpleName() + ")");
            return;
        }
        throw new AssertionError("Exceção esperada: " + cenario);
    }
}
