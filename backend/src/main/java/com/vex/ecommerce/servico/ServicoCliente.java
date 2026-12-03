package com.vex.ecommerce.servico;

import com.vex.ecommerce.excecao.CadastroDuplicadoException;
import com.vex.ecommerce.excecao.ConflitoDeEstadoException;
import com.vex.ecommerce.modelo.Cliente;
import com.vex.ecommerce.persistencia.ClienteRepository;
import com.vex.ecommerce.persistencia.PedidoRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
@Transactional
public class ServicoCliente {
    private final ClienteRepository clientes;
    private final PedidoRepository pedidos;

    public ServicoCliente(ClienteRepository clientes, PedidoRepository pedidos) {
        this.clientes = clientes;
        this.pedidos = pedidos;
    }

    @Transactional(rollbackFor = CadastroDuplicadoException.class)
    public long cadastrar(String nome, String cpf, String email, String telefone, String endereco)
            throws CadastroDuplicadoException {
        return cadastrar(nome, cpf, email, telefone, endereco, null);
    }

    @Transactional(rollbackFor = CadastroDuplicadoException.class)
    public long cadastrar(String nome, String cpf, String email, String telefone, String endereco, String cep)
            throws CadastroDuplicadoException {
        Cliente cliente = new Cliente(nome, cpf, email, telefone, endereco);
        cliente.setCep(cep);
        try {
            return clientes.saveAndFlush(cliente).getId();
        } catch (DataIntegrityViolationException erro) {
            throw new CadastroDuplicadoException("cliente", "CPF");
        }
    }

    @Transactional(readOnly = true)
    public Optional<Cliente> buscar(long id) {
        return clientes.findById(id);
    }

    @Transactional(readOnly = true)
    public List<Cliente> listar() {
        return clientes.findAll(Sort.by("id"));
    }

    public void atualizar(long id, String nome, String email, String telefone, String endereco) {
        atualizar(id, nome, email, telefone, endereco, null);
    }

    public void atualizar(long id, String nome, String email, String telefone, String endereco, String cep) {
        Cliente cliente = exigirCliente(id);
        cliente.setNome(nome);
        cliente.setEmail(email);
        cliente.setTelefone(telefone);
        cliente.setEndereco(endereco);
        if (cep != null) {
            cliente.setCep(cep);
        }
    }

    public void excluir(long id) {
        Cliente cliente = exigirCliente(id);
        if (pedidos.existsByClienteId(id)) {
            throw new ConflitoDeEstadoException("O cliente " + id + " possui pedidos e não pode ser excluído.");
        }
        try {
            clientes.delete(cliente);
            clientes.flush();
        } catch (DataIntegrityViolationException erro) {
            throw new ConflitoDeEstadoException("O cliente " + id + " possui pedidos e não pode ser excluído.", erro);
        }
    }

    private Cliente exigirCliente(long id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Informe um ID positivo: " + id);
        }
        return clientes.findById(id).orElseThrow(() -> new NoSuchElementException("Cliente não encontrado: " + id));
    }
}
