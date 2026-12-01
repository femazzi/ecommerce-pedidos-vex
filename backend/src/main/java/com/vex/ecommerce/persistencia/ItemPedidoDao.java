package com.vex.ecommerce.persistencia;

import com.vex.ecommerce.modelo.ItemPedido;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class ItemPedidoDao implements Repositorio<ItemPedidoDao.NovoItem, ItemPedidoDao.ItemSalvo> {
    private final ConexaoJdbc conexao;

    public ItemPedidoDao(ConexaoJdbc conexao) {
        this.conexao = conexao;
    }

    @Override
    public long inserir(NovoItem entrada) {
        try (var banco = conexao.abrir()) {
            return inserir(banco, entrada.pedidoId(), entrada.item(), true);
        } catch (SQLException causa) {
            throw PersistenciaException.traduzirReferencia(causa, "Não foi possível inserir o item.",
                    "O pedido ou o produto do item não está mais disponível.");
        }
    }

    long inserir(Connection banco, long pedidoId, ItemPedido item, boolean exigirPedidoAberto) throws SQLException {
        String sql = """
                INSERT INTO itens_pedido (pedido_id, produto_id, quantidade, preco_praticado)
                SELECT pedido.id, produto.id, ?, ?
                FROM pedidos pedido CROSS JOIN produtos produto
                WHERE pedido.id = ? AND produto.codigo = ? AND produto.ativo
                  AND (NOT ? OR pedido.situacao = 'ABERTO')
                FOR SHARE OF pedido
                RETURNING id
                """;
        try (var comando = banco.prepareStatement(sql)) {
            comando.setInt(1, item.getQuantidade());
            comando.setBigDecimal(2, item.getPrecoPraticado());
            comando.setLong(3, pedidoId);
            comando.setString(4, item.getProduto().getCodigo());
            comando.setBoolean(5, exigirPedidoAberto);
            try (var resultado = comando.executeQuery()) {
                if (!resultado.next()) {
                    throw new PersistenciaException("Informe um pedido disponível e um produto ativo para incluir o item.");
                }
                return resultado.getLong("id");
            }
        }
    }

    void excluirPorPedido(Connection banco, long pedidoId) throws SQLException {
        try (var comando = banco.prepareStatement("DELETE FROM itens_pedido WHERE pedido_id = ?")) {
            comando.setLong(1, pedidoId);
            comando.executeUpdate(); // Um pedido novo ou um rascunho vazio pode não ter itens anteriores.
        }
    }

    @Override
    public Optional<ItemSalvo> buscarPorId(long id) {
        return consultar("id", id).stream().findFirst();
    }

    public List<ItemSalvo> listarPorPedido(long pedidoId) {
        return consultar("pedido_id", pedidoId);
    }

    private List<ItemSalvo> consultar(String coluna, long id) {
        String sql = """
                SELECT id, produto_id, quantidade, preco_praticado
                FROM itens_pedido WHERE %s = ? ORDER BY id
                """.formatted(coluna);
        try (var banco = conexao.abrir(); var comando = banco.prepareStatement(sql)) {
            comando.setLong(1, id);
            List<ItemSalvo> itens = new ArrayList<>();
            try (var resultado = comando.executeQuery()) {
                while (resultado.next()) {
                    itens.add(new ItemSalvo(resultado.getLong("id"), resultado.getLong("produto_id"),
                            resultado.getInt("quantidade"), resultado.getBigDecimal("preco_praticado")));
                }
            }
            return List.copyOf(itens);
        } catch (SQLException causa) {
            throw new PersistenciaException("Não foi possível consultar os itens do pedido.", causa);
        }
    }

    @Override
    public void atualizar(long id, NovoItem entrada) {
        PersistenciaException.validarId(id);
        String sql = """
                WITH pedido_aberto AS MATERIALIZED (
                    SELECT id FROM pedidos WHERE id = ? AND situacao = 'ABERTO' FOR SHARE
                )
                UPDATE itens_pedido
                SET quantidade = ?
                FROM pedido_aberto
                WHERE itens_pedido.id = ? AND pedido_id = pedido_aberto.id
                  AND produto_id = (SELECT id FROM produtos WHERE codigo = ? AND ativo)
                """;
        try (var banco = conexao.abrir(); var comando = banco.prepareStatement(sql)) {
            comando.setLong(1, entrada.pedidoId());
            comando.setInt(2, entrada.item().getQuantidade());
            comando.setLong(3, id);
            comando.setString(4, entrada.item().getProduto().getCodigo());
            PersistenciaException.exigirAlteracao(comando.executeUpdate(),
                    "Item " + id + " indisponível para atualização. Confira o pedido aberto e o produto ativo.");
        } catch (SQLException causa) {
            throw new PersistenciaException("Não foi possível atualizar o item " + id + ".", causa);
        }
    }

    @Override
    public void excluir(long id) {
        PersistenciaException.validarId(id);
        String sql = """
                WITH pedido_aberto AS MATERIALIZED (
                    SELECT pedidos.id FROM pedidos JOIN itens_pedido ON pedidos.id = itens_pedido.pedido_id
                    WHERE itens_pedido.id = ? AND pedidos.situacao = 'ABERTO' FOR SHARE OF pedidos
                )
                DELETE FROM itens_pedido USING pedido_aberto
                WHERE itens_pedido.id = ? AND pedido_id = pedido_aberto.id
                """;
        try (var banco = conexao.abrir(); var comando = banco.prepareStatement(sql)) {
            comando.setLong(1, id);
            comando.setLong(2, id);
            PersistenciaException.exigirAlteracao(comando.executeUpdate(),
                    "Item " + id + " não encontrado ou associado a um pedido pago.");
        } catch (SQLException causa) {
            throw new PersistenciaException("Não foi possível excluir o item " + id + ".", causa);
        }
    }

    public record NovoItem(long pedidoId, ItemPedido item) {
        public NovoItem {
            PersistenciaException.validarId(pedidoId);
            if (item == null) {
                throw new IllegalArgumentException("Informe o item do pedido.");
            }
        }
    }

    public record ItemSalvo(long id, long produtoId, int quantidade, BigDecimal precoPraticado) {
    }
}
