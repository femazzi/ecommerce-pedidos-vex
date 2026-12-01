package com.vex.ecommerce.persistencia;

import com.vex.ecommerce.modelo.Cliente;
import com.vex.ecommerce.modelo.ItemPedido;
import com.vex.ecommerce.modelo.Pedido;
import com.vex.ecommerce.modelo.SituacaoPedido;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;

public final class PedidoDao {
    private final ConexaoJdbc conexao;
    private final ItemPedidoDao itens;

    public PedidoDao(ConexaoJdbc conexao) {
        this.conexao = conexao;
        this.itens = new ItemPedidoDao(conexao);
    }

    public long inserir(Pedido pedido) {
        try (var banco = conexao.abrir()) {
            banco.setAutoCommit(false);
            try {
                long id = inserirCabecalho(banco, pedido);
                for (ItemPedido item : pedido.getItens()) {
                    itens.inserir(banco, id, item);
                }
                banco.commit();
                return id;
            } catch (SQLException | RuntimeException causa) {
                try {
                    banco.rollback();
                } catch (SQLException falhaNoRollback) {
                    causa.addSuppressed(falhaNoRollback);
                }
                throw causa;
            }
        } catch (SQLException causa) {
            throw new PersistenciaException("Não foi possível inserir o pedido e seus itens.", causa);
        }
    }

    private long inserirCabecalho(Connection banco, Pedido pedido) throws SQLException {
        String sql = """
                INSERT INTO pedidos (numero, cliente_id, criado_em, situacao)
                VALUES (?, (SELECT id FROM clientes WHERE cpf = ?), ?, ?) RETURNING id
                """;
        try (var comando = banco.prepareStatement(sql)) {
            comando.setString(1, pedido.getNumero());
            comando.setString(2, Cliente.normalizarCpf(pedido.getCliente().getCpf()));
            comando.setObject(3, pedido.getData());
            comando.setString(4, pedido.getSituacao().name());
            try (var resultado = comando.executeQuery()) {
                resultado.next();
                return resultado.getLong("id");
            }
        }
    }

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

    public record PedidoSalvo(long id, String numero, long clienteId, LocalDateTime criadoEm, SituacaoPedido situacao) {
    }
}
