package com.vex.ecommerce.persistencia;

import com.vex.ecommerce.modelo.ItemPedido;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class ItemPedidoDao {
    private final ConexaoJdbc conexao;

    public ItemPedidoDao(ConexaoJdbc conexao) {
        this.conexao = conexao;
    }

    long inserir(Connection banco, long pedidoId, ItemPedido item) throws SQLException {
        String sql = """
                INSERT INTO itens_pedido (pedido_id, produto_id, quantidade, preco_praticado)
                VALUES (?, (SELECT id FROM produtos WHERE codigo = ?), ?, ?) RETURNING id
                """;
        try (var comando = banco.prepareStatement(sql)) {
            comando.setLong(1, pedidoId);
            comando.setString(2, item.getProduto().getCodigo());
            comando.setInt(3, item.getQuantidade());
            comando.setBigDecimal(4, item.getPrecoPraticado());
            try (var resultado = comando.executeQuery()) {
                resultado.next();
                return resultado.getLong("id");
            }
        }
    }

    public List<ItemSalvo> listarPorPedido(long pedidoId) {
        String sql = """
                SELECT id, produto_id, quantidade, preco_praticado
                FROM itens_pedido WHERE pedido_id = ? ORDER BY id
                """;
        try (var banco = conexao.abrir(); var comando = banco.prepareStatement(sql)) {
            comando.setLong(1, pedidoId);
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

    public record ItemSalvo(long id, long produtoId, int quantidade, BigDecimal precoPraticado) {
    }
}
