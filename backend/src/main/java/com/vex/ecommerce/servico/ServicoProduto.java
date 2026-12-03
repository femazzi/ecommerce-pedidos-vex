package com.vex.ecommerce.servico;

import com.vex.ecommerce.excecao.CadastroDuplicadoException;
import com.vex.ecommerce.excecao.ConflitoDeEstadoException;
import com.vex.ecommerce.modelo.Produto;
import com.vex.ecommerce.persistencia.ProdutoRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
@Transactional
public class ServicoProduto {
    private final ProdutoRepository produtos;

    public ServicoProduto(ProdutoRepository produtos) {
        this.produtos = produtos;
    }

    @Transactional(rollbackFor = CadastroDuplicadoException.class)
    public long cadastrar(String codigo, String nome, BigDecimal preco, int estoque, String descricao)
            throws CadastroDuplicadoException {
        return cadastrar(codigo, nome, preco, estoque, descricao, null);
    }

    @Transactional(rollbackFor = CadastroDuplicadoException.class)
    public long cadastrar(String codigo, String nome, BigDecimal preco, int estoque, String descricao, String categoria)
            throws CadastroDuplicadoException {
        var produto = new Produto(codigo, nome, preco, estoque);
        produto.setDescricao(descricao);
        if (categoria != null) {
            produto.setCategoria(categoria);
        }
        try {
            return produtos.saveAndFlush(produto).getId();
        } catch (DataIntegrityViolationException erro) {
            throw new CadastroDuplicadoException("produto", "código");
        }
    }

    @Transactional(readOnly = true)
    public Optional<Produto> buscar(long id) {
        return produtos.findByIdAndAtivoTrue(id);
    }

    @Transactional(readOnly = true)
    public List<Produto> listar() {
        return produtos.findAllByAtivoTrueOrderById();
    }

    public void atualizar(long id, String nome, String descricao, BigDecimal preco) {
        atualizar(id, nome, descricao, preco, null, null, null);
    }

    public void atualizar(long id, String nome, String descricao, BigDecimal preco,
                          String categoria, Integer estoqueEsperado, Integer estoque) {
        if ((estoqueEsperado == null) != (estoque == null)) {
            throw new IllegalArgumentException("Informe o estoque esperado e o novo estoque juntos.");
        }
        Produto produto = produtoParaAlterar(id);
        if (estoque != null) {
            ajustarEstoque(produto, estoqueEsperado, estoque);
        }
        produto.setNome(nome);
        produto.setDescricao(descricao);
        produto.setPreco(preco);
        if (categoria != null) {
            produto.setCategoria(categoria);
        }
    }

    public void ajustarEstoque(long id, int estoqueEsperado, int novoEstoque) {
        ajustarEstoque(produtoParaAlterar(id), estoqueEsperado, novoEstoque);
    }

    private void ajustarEstoque(Produto produto, int estoqueEsperado, int novoEstoque) {
        if (estoqueEsperado < 0) {
            throw new IllegalArgumentException("O estoque esperado deve ser não negativo.");
        }
        if (produto.getQuantidadeEmEstoque() != estoqueEsperado) {
            throw new ConflitoDeEstadoException("O estoque mudou. Consulte o saldo atual antes de ajustar.");
        }
        produto.setQuantidadeEmEstoque(novoEstoque);
    }

    public void excluir(long id) {
        produtoParaAlterar(id).setAtivo(false);
    }

    private Produto produtoParaAlterar(long id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Informe um ID positivo: " + id);
        }
        return produtos.findParaAlterarById(id).filter(Produto::isAtivo)
                .orElseThrow(() -> new NoSuchElementException("Produto ativo não encontrado: " + id));
    }
}
