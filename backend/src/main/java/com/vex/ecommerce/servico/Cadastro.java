package com.vex.ecommerce.servico;

import com.vex.ecommerce.excecao.CadastroDuplicadoException;
import com.vex.ecommerce.excecao.ClienteNaoEncontradoException;
import com.vex.ecommerce.modelo.Cliente;
import com.vex.ecommerce.modelo.Produto;

import java.util.HashMap;
import java.util.Map;

public class Cadastro {
    private final Map<String, Produto> produtos = new HashMap<>();
    private final Map<String, Cliente> clientes = new HashMap<>();

    public void cadastrarProduto(Produto produto) throws CadastroDuplicadoException {
        if (produto == null) {
            throw new IllegalArgumentException("Preencha os dados do produto antes de cadastrar.");
        }
        if (produtos.putIfAbsent(produto.getCodigo(), produto) != null) {
            throw new CadastroDuplicadoException("produto", "código");
        }
    }

    public void cadastrarCliente(Cliente cliente) throws CadastroDuplicadoException {
        if (cliente == null) {
            throw new IllegalArgumentException("Preencha os dados do cliente antes de cadastrar.");
        }
        String cpf = Cliente.normalizarCpf(cliente.getCpf());
        if (clientes.putIfAbsent(cpf, cliente) != null) {
            throw new CadastroDuplicadoException("cliente", "CPF");
        }
    }

    public Cliente buscarCliente(String cpf) throws ClienteNaoEncontradoException {
        String documento = Cliente.normalizarCpf(cpf);
        Cliente cliente = clientes.get(documento);
        if (cliente == null) {
            throw new ClienteNaoEncontradoException(documento);
        }
        return cliente;
    }
}
