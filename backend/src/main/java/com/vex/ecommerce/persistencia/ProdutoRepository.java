package com.vex.ecommerce.persistencia;

import com.vex.ecommerce.modelo.Produto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {
    Optional<Produto> findByIdAndAtivoTrue(long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Produto> findParaAlterarById(long id);
}
