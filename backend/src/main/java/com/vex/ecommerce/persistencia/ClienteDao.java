package com.vex.ecommerce.persistencia;

import com.vex.ecommerce.modelo.Cliente;

import java.sql.SQLException;
import java.util.Optional;

public final class ClienteDao implements Repositorio<Cliente, Cliente> {
    private final ConexaoJdbc conexao;

    public ClienteDao(ConexaoJdbc conexao) {
        this.conexao = conexao;
    }

    @Override
    public long inserir(Cliente cliente) {
        String sql = """
                INSERT INTO clientes (cpf, nome, email, telefone, endereco)
                VALUES (?, ?, ?, ?, ?) RETURNING id
                """;
        try (var banco = conexao.abrir(); var comando = banco.prepareStatement(sql)) {
            comando.setString(1, Cliente.normalizarCpf(cliente.getCpf()));
            comando.setString(2, cliente.getNome());
            comando.setString(3, cliente.getEmail());
            comando.setString(4, cliente.getTelefone());
            comando.setString(5, cliente.getEndereco());
            try (var resultado = comando.executeQuery()) {
                resultado.next();
                return resultado.getLong("id");
            }
        } catch (SQLException causa) {
            throw new PersistenciaException("Não foi possível inserir o cliente.", causa);
        }
    }

    @Override
    public Optional<Cliente> buscarPorId(long id) {
        String sql = "SELECT cpf, nome, email, telefone, endereco FROM clientes WHERE id = ?";
        try (var banco = conexao.abrir(); var comando = banco.prepareStatement(sql)) {
            comando.setLong(1, id);
            try (var resultado = comando.executeQuery()) {
                if (!resultado.next()) {
                    return Optional.empty();
                }
                return Optional.of(new Cliente(resultado.getString("nome"), resultado.getString("cpf"),
                        resultado.getString("email"), resultado.getString("telefone"), resultado.getString("endereco")));
            }
        } catch (SQLException causa) {
            throw new PersistenciaException("Não foi possível consultar o cliente.", causa);
        }
    }

    @Override
    public void atualizar(long id, Cliente cliente) {
        PersistenciaException.validarId(id);
        String sql = "UPDATE clientes SET nome = ?, email = ?, telefone = ?, endereco = ? WHERE id = ?";
        try (var banco = conexao.abrir(); var comando = banco.prepareStatement(sql)) {
            comando.setString(1, cliente.getNome());
            comando.setString(2, cliente.getEmail());
            comando.setString(3, cliente.getTelefone());
            comando.setString(4, cliente.getEndereco());
            comando.setLong(5, id);
            PersistenciaException.exigirAlteracao(comando.executeUpdate(), "Cliente não encontrado: " + id);
        } catch (SQLException causa) {
            throw new PersistenciaException("Não foi possível atualizar o cliente " + id + ".", causa);
        }
    }

    @Override
    public void excluir(long id) {
        PersistenciaException.validarId(id);
        try (var banco = conexao.abrir(); var comando = banco.prepareStatement("DELETE FROM clientes WHERE id = ?")) {
            comando.setLong(1, id);
            PersistenciaException.exigirAlteracao(comando.executeUpdate(), "Cliente não encontrado: " + id);
        } catch (SQLException causa) {
            throw PersistenciaException.traduzirReferencia(causa, "Não foi possível excluir o cliente " + id + ".",
                    "O cliente " + id + " possui pedidos e não pode ser excluído.");
        }
    }
}
