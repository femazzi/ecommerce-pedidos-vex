package com.vex.ecommerce.api;

import com.vex.ecommerce.excecao.CadastroDuplicadoException;
import com.vex.ecommerce.modelo.Produto;
import com.vex.ecommerce.servico.ServicoProduto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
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

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/produtos")
class ProdutoController {
    private final ServicoProduto produtos;

    ProdutoController(ServicoProduto produtos) {
        this.produtos = produtos;
    }

    record Cadastro(@NotBlank String codigo, @NotBlank String nome, String descricao,
                    @NotNull @Positive BigDecimal preco, @NotNull @PositiveOrZero Integer estoque,
                    String categoria) {}

    record Edicao(@NotBlank String nome, String descricao, @NotNull @Positive BigDecimal preco,
                  String categoria, @PositiveOrZero Integer estoqueEsperado, @PositiveOrZero Integer estoque) {}

    record Ajuste(@NotNull @PositiveOrZero Integer estoqueEsperado, @NotNull @PositiveOrZero Integer estoque) {}

    record Resposta(long id, String codigo, String nome, String descricao, BigDecimal preco, int estoque,
                    String categoria, String precoExato) {
        static Resposta de(Produto produto) {
            return new Resposta(produto.getId(), produto.getCodigo(), produto.getNome(), produto.getDescricao(),
                    produto.getPreco(), produto.getQuantidadeEmEstoque(), produto.getCategoria(),
                    produto.getPreco().toPlainString());
        }
    }

    @GetMapping
    List<Resposta> listar() {
        return produtos.listar().stream().map(Resposta::de).toList();
    }

    @GetMapping("/{id}")
    Resposta buscar(@PathVariable long id) {
        return Resposta.de(Recursos.exigir(produtos.buscar(Recursos.id(id)), "Produto ativo", id));
    }

    @PostMapping
    ResponseEntity<Resposta> cadastrar(@Valid @RequestBody Cadastro entrada) throws CadastroDuplicadoException {
        long id = produtos.cadastrar(entrada.codigo(), entrada.nome(), entrada.preco(), entrada.estoque(),
                entrada.descricao(), entrada.categoria());
        return Recursos.criado(id, buscar(id));
    }

    @PutMapping("/{id}")
    Resposta atualizar(@PathVariable long id, @Valid @RequestBody Edicao entrada) {
        produtos.atualizar(id, entrada.nome(), entrada.descricao(), entrada.preco(),
                entrada.categoria(), entrada.estoqueEsperado(), entrada.estoque());
        return buscar(id);
    }

    @PutMapping("/{id}/estoque")
    Resposta ajustar(@PathVariable long id, @Valid @RequestBody Ajuste entrada) {
        produtos.ajustarEstoque(id, entrada.estoqueEsperado(), entrada.estoque());
        return buscar(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@PathVariable long id) {
        produtos.excluir(id);
    }
}
