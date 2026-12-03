package com.vex.ecommerce.api;

import com.vex.ecommerce.excecao.CadastroDuplicadoException;
import com.vex.ecommerce.modelo.Cliente;
import com.vex.ecommerce.servico.ServicoCliente;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/clientes")
class ClienteController {
    private final ServicoCliente clientes;

    ClienteController(ServicoCliente clientes) {
        this.clientes = clientes;
    }

    record Cadastro(@NotBlank String nome, @NotBlank String cpf, @NotBlank @Email String email,
                    @NotBlank String telefone, @NotBlank String endereco, String cep) {}

    record Edicao(@NotBlank String nome, @NotBlank @Email String email,
                  @NotBlank String telefone, @NotBlank String endereco, String cep) {}

    record Resposta(long id, String nome, String cpf, String email, String telefone, String endereco, String cep) {
        static Resposta de(Cliente cliente) {
            return new Resposta(cliente.getId(), cliente.getNome(), cliente.getCpf(), cliente.getEmail(),
                    cliente.getTelefone(), cliente.getEndereco(), cliente.getCep());
        }
    }

    @GetMapping
    List<Resposta> listar() {
        return clientes.listar().stream().map(Resposta::de).toList();
    }

    @GetMapping("/{id}")
    Resposta buscar(@PathVariable long id) {
        return Resposta.de(Recursos.exigir(clientes.buscar(Recursos.id(id)), "Cliente", id));
    }

    @PostMapping
    ResponseEntity<Resposta> cadastrar(@Valid @RequestBody Cadastro entrada) throws CadastroDuplicadoException {
        long id = clientes.cadastrar(entrada.nome(), entrada.cpf(), entrada.email(), entrada.telefone(),
                entrada.endereco(), entrada.cep());
        return Recursos.criado(id, buscar(id));
    }

    @PutMapping("/{id}")
    Resposta atualizar(@PathVariable long id, @Valid @RequestBody Edicao entrada) {
        clientes.atualizar(id, entrada.nome(), entrada.email(), entrada.telefone(), entrada.endereco(), entrada.cep());
        return buscar(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@PathVariable long id) {
        clientes.excluir(id);
    }
}
