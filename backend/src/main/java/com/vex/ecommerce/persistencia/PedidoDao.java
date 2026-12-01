package com.vex.ecommerce.persistencia;

import com.vex.ecommerce.modelo.Cliente;
import com.vex.ecommerce.modelo.ItemPedido;
import com.vex.ecommerce.modelo.Pedido;
import com.vex.ecommerce.modelo.SituacaoPedido;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.TreeMap;

public final class PedidoDao implements Repositorio<Pedido, PedidoDao.PedidoSalvo> {
    private final ConexaoJdbc conexao;
    private final ItemPedidoDao itens;
    private final ProdutoDao produtos;

    public PedidoDao(ConexaoJdbc conexao) {
        this.conexao = conexao;
        this.itens = new ItemPedidoDao(conexao);
        this.produtos = new ProdutoDao(conexao);
    }

    @Override
    public long inserir(Pedido pedido) {
        return gravar(pedido, false);
    }

    public long finalizar(Pedido pedido) {
        if (pedido.getSituacao() != SituacaoPedido.PAGO) {
            throw new IllegalArgumentException("Pague o pedido antes de finalizar sua persistência.");
        }
        return gravar(pedido, true);
    }

    private long gravar(Pedido pedido, boolean aceitarRascunhoExistente) {
        boolean baixarEstoque = pedido.getSituacao() == SituacaoPedido.PAGO;
        try (var banco = conexao.abrir()) {
            boolean autoCommitOriginal = banco.getAutoCommit();
            banco.setAutoCommit(false);
            boolean transacaoEncerrada = false;
            Throwable falha = null;
            try {
                long id = gravarCabecalho(banco, pedido, aceitarRascunhoExistente);
                if (aceitarRascunhoExistente) {
                    itens.excluirPorPedido(banco, id);
                }
                for (ItemPedido item : pedido.getItens()) {
                    itens.inserir(banco, id, item, false);
                }
                if (baixarEstoque) {
                    baixarEstoque(banco, pedido);
                }
                banco.commit();
                transacaoEncerrada = true;
                return id;
            } catch (SQLException | RuntimeException causa) {
                falha = causa;
                try {
                    banco.rollback();
                    transacaoEncerrada = true;
                } catch (SQLException falhaNoRollback) {
                    causa.addSuppressed(falhaNoRollback);
                }
                throw causa;
            } finally {
                if (transacaoEncerrada) {
                    try {
                        banco.setAutoCommit(autoCommitOriginal);
                    } catch (SQLException falhaAoRestaurar) {
                        if (falha != null) {
                            falha.addSuppressed(falhaAoRestaurar);
                        } else {
                            throw falhaAoRestaurar;
                        }
                    }
                }
            }
        } catch (SQLException causa) {
            throw PersistenciaException.traduzirReferencia(causa, "Não foi possível gravar o pedido e seus itens.",
                    "O cliente ou algum produto do pedido não está mais disponível.");
        }
    }

    private void baixarEstoque(Connection banco, Pedido pedido) throws SQLException {
        // Mantém a mesma ordem de bloqueio de produtos em finalizações concorrentes.
        var quantidades = new TreeMap<String, Long>();
        for (ItemPedido item : pedido.getItens()) {
            quantidades.merge(item.getProduto().getCodigo(), (long) item.getQuantidade(), Long::sum);
        }
        for (var produto : quantidades.entrySet()) {
            produtos.baixarEstoque(banco, produto.getKey(), produto.getValue());
        }
    }

    private long gravarCabecalho(Connection banco, Pedido pedido, boolean aceitarRascunhoExistente) throws SQLException {
        String sql = """
                INSERT INTO pedidos (numero, cliente_id, criado_em, situacao)
                SELECT ?, id, ?, ? FROM clientes WHERE cpf = ?
                """;
        if (aceitarRascunhoExistente) {
            sql += """
                    ON CONFLICT (numero) DO UPDATE SET situacao = EXCLUDED.situacao
                    WHERE pedidos.situacao = 'ABERTO' AND pedidos.cliente_id = EXCLUDED.cliente_id
                    """;
        }
        sql += " RETURNING id";
        try (var comando = banco.prepareStatement(sql)) {
            comando.setString(1, pedido.getNumero());
            comando.setObject(2, pedido.getData());
            comando.setString(3, pedido.getSituacao().name());
            comando.setString(4, Cliente.normalizarCpf(pedido.getCliente().getCpf()));
            try (var resultado = comando.executeQuery()) {
                if (!resultado.next()) {
                    throw new PersistenciaException(aceitarRascunhoExistente
                            ? "Confira se o cliente está cadastrado e se o pedido " + pedido.getNumero()
                                    + " ainda está aberto para esse cliente."
                            : "Cadastre o cliente antes de gravar o pedido " + pedido.getNumero() + ".");
                }
                return resultado.getLong("id");
            }
        }
    }

    @Override
    public Optional<PedidoSalvo> buscarPorId(long id) {
        String sql = "SELECT id, numero, cliente_id, criado_em, situacao FROM pedidos WHERE id = ?";
        try (var banco = conexao.abrir(); var comando = banco.prepareStatement(sql)) {
            comando.setLong(1, id);
            try (var resultado = comando.executeQuery()) {
                if (!resultado.next()) {
                    return Optional.empty();
                }
                return Optional.of(new PedidoSalvo(resultado.getLong("id"), resultado.getString("numero"),
                        resultado.getLong("cliente_id"), resultado.getObject("criado_em", LocalDateTime.class),
                        SituacaoPedido.valueOf(resultado.getString("situacao"))));
            }
        } catch (SQLException causa) {
            throw new PersistenciaException("Não foi possível consultar o pedido.", causa);
        }
    }

    @Override
    public void atualizar(long id, Pedido pedido) {
        PersistenciaException.validarId(id);
        if (pedido.getSituacao() != SituacaoPedido.ABERTO) {
            throw new IllegalArgumentException("A atualização de cadastro exige um pedido aberto.");
        }
        String sql = """
                UPDATE pedidos SET cliente_id = clientes.id FROM clientes
                WHERE pedidos.id = ? AND pedidos.situacao = 'ABERTO' AND clientes.cpf = ?
                """;
        try (var banco = conexao.abrir(); var comando = banco.prepareStatement(sql)) {
            comando.setLong(1, id);
            comando.setString(2, Cliente.normalizarCpf(pedido.getCliente().getCpf()));
            PersistenciaException.exigirAlteracao(comando.executeUpdate(),
                    "Confira se o pedido " + id + " está aberto e se o cliente está cadastrado.");
        } catch (SQLException causa) {
            throw new PersistenciaException("Não foi possível atualizar o pedido " + id + ".", causa);
        }
    }

    @Override
    public void excluir(long id) {
        PersistenciaException.validarId(id);
        String sql = "DELETE FROM pedidos WHERE id = ? AND situacao = 'ABERTO'";
        try (var banco = conexao.abrir(); var comando = banco.prepareStatement(sql)) {
            comando.setLong(1, id);
            PersistenciaException.exigirAlteracao(comando.executeUpdate(),
                    "Pedido " + id + " não encontrado ou já pago.");
        } catch (SQLException causa) {
            throw new PersistenciaException("Não foi possível excluir o pedido " + id + ".", causa);
        }
    }

    public record PedidoSalvo(long id, String numero, long clienteId, LocalDateTime criadoEm, SituacaoPedido situacao) {
    }
}
