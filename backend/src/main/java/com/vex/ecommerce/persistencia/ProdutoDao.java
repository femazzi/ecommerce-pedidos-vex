package com.vex.ecommerce.persistencia;

import com.vex.ecommerce.modelo.Produto;

import java.sql.SQLException;
import java.util.Optional;

public final class ProdutoDao {
    private final ConexaoJdbc conexao;

    public ProdutoDao(ConexaoJdbc conexao) {
        this.conexao = conexao;
    }

    public long inserir(Produto produto) {
        String sql = """
                INSERT INTO produtos (codigo, nome, descricao, preco, estoque, ativo)
                VALUES (?, ?, ?, ?, ?, ?) RETURNING id
                """;
        try (var banco = conexao.abrir(); var comando = banco.prepareStatement(sql)) {
            comando.setString(1, produto.getCodigo());
            comando.setString(2, produto.getNome());
            comando.setString(3, produto.getDescricao());
            comando.setBigDecimal(4, produto.getPreco());
            comando.setInt(5, produto.getQuantidadeEmEstoque());
            comando.setBoolean(6, produto.isAtivo());
            try (var resultado = comando.executeQuery()) {
                resultado.next();
                return resultado.getLong("id");
            }
        } catch (SQLException causa) {
            throw new PersistenciaException("Não foi possível inserir o produto.", causa);
        }
    }

    public Optional<Produto> buscarPorId(long id) {
        String sql = "SELECT codigo, nome, descricao, preco, estoque, ativo FROM produtos WHERE id = ?";
        try (var banco = conexao.abrir(); var comando = banco.prepareStatement(sql)) {
            comando.setLong(1, id);
            try (var resultado = comando.executeQuery()) {
                if (!resultado.next()) {
                    return Optional.empty();
                }
                Produto produto = new Produto(resultado.getString("codigo"), resultado.getString("nome"),
                        resultado.getBigDecimal("preco"), resultado.getInt("estoque"));
                produto.setDescricao(resultado.getString("descricao"));
                produto.setAtivo(resultado.getBoolean("ativo"));
                return Optional.of(produto);
            }
        } catch (SQLException causa) {
            throw new PersistenciaException("Não foi possível consultar o produto.", causa);
        }
    }
}
