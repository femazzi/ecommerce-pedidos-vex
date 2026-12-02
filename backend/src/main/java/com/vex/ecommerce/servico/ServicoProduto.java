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
        var produto = new Produto(codigo, nome, preco, estoque);
        produto.setDescricao(descricao);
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
        Produto produto = produtoParaAlterar(id);
        produto.setNome(nome);
        produto.setDescricao(descricao);
        produto.setPreco(preco);
    }

    public void ajustarEstoque(long id, int estoqueEsperado, int novoEstoque) {
        if (estoqueEsperado < 0) {
            throw new IllegalArgumentException("O estoque esperado deve ser não negativo.");
        }
        Produto produto = produtoParaAlterar(id);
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
