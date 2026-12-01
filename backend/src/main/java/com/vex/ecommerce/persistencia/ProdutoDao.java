package com.vex.ecommerce.persistencia;

import com.vex.ecommerce.modelo.Produto;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

public final class ProdutoDao implements Repositorio<Produto, Produto> {
    private final ConexaoJdbc conexao;

    public ProdutoDao(ConexaoJdbc conexao) {
        this.conexao = conexao;
    }

    @Override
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

    @Override
    public Optional<Produto> buscarPorId(long id) {
        String sql = "SELECT codigo, nome, descricao, preco, estoque FROM produtos WHERE id = ? AND ativo";
        try (var banco = conexao.abrir(); var comando = banco.prepareStatement(sql)) {
            comando.setLong(1, id);
            try (var resultado = comando.executeQuery()) {
                if (!resultado.next()) {
                    return Optional.empty();
                }
                Produto produto = new Produto(resultado.getString("codigo"), resultado.getString("nome"),
                        resultado.getBigDecimal("preco"), resultado.getInt("estoque"));
                produto.setDescricao(resultado.getString("descricao"));
                return Optional.of(produto);
            }
        } catch (SQLException causa) {
            throw new PersistenciaException("Não foi possível consultar o produto.", causa);
        }
    }

    @Override
    public void atualizar(long id, Produto produto) {
        PersistenciaException.validarId(id);
        String sql = "UPDATE produtos SET nome = ?, descricao = ?, preco = ? WHERE id = ? AND ativo";
        try (var banco = conexao.abrir(); var comando = banco.prepareStatement(sql)) {
            comando.setString(1, produto.getNome());
            comando.setString(2, produto.getDescricao());
            comando.setBigDecimal(3, produto.getPreco());
            comando.setLong(4, id);
            PersistenciaException.exigirAlteracao(comando.executeUpdate(), "Produto ativo não encontrado: " + id);
        } catch (SQLException causa) {
            throw new PersistenciaException("Não foi possível atualizar o produto " + id + ".", causa);
        }
    }

    public void ajustarEstoque(long id, int estoqueEsperado, int novoEstoque) {
        PersistenciaException.validarId(id);
        if (estoqueEsperado < 0 || novoEstoque < 0) {
            throw new IllegalArgumentException("Os valores de estoque devem ser não negativos.");
        }
        String sql = "UPDATE produtos SET estoque = ? WHERE id = ? AND ativo AND estoque = ?";
        try (var banco = conexao.abrir(); var comando = banco.prepareStatement(sql)) {
            comando.setInt(1, novoEstoque);
            comando.setLong(2, id);
            comando.setInt(3, estoqueEsperado);
            PersistenciaException.exigirAlteracao(comando.executeUpdate(),
                    "Produto " + id + " indisponível ou com estoque alterado. Consulte o estoque atual antes de ajustar.");
        } catch (SQLException causa) {
            throw new PersistenciaException("Não foi possível ajustar o estoque do produto " + id + ".", causa);
        }
    }

    @Override
    public void excluir(long id) {
        PersistenciaException.validarId(id);
        try (var banco = conexao.abrir();
             var comando = banco.prepareStatement("UPDATE produtos SET ativo = FALSE WHERE id = ? AND ativo")) {
            comando.setLong(1, id);
            PersistenciaException.exigirAlteracao(comando.executeUpdate(), "Produto ativo não encontrado: " + id);
        } catch (SQLException causa) {
            throw new PersistenciaException("Não foi possível desativar o produto " + id + ".", causa);
        }
    }

    void baixarEstoque(Connection banco, String codigo, long quantidade) throws SQLException {
        String sql = "UPDATE produtos SET estoque = estoque - ? WHERE codigo = ? AND ativo AND estoque >= ?";
        try (var comando = banco.prepareStatement(sql)) {
            comando.setLong(1, quantidade);
            comando.setString(2, codigo);
            comando.setLong(3, quantidade);
            PersistenciaException.exigirAlteracao(comando.executeUpdate(),
                    "Produto " + codigo + " inativo, inexistente ou sem estoque para " + quantidade + " unidade(s).");
        }
    }
}
