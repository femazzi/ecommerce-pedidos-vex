package com.vex.ecommerce.persistencia;

import com.vex.ecommerce.modelo.ItemPedido;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ItemPedidoRepository extends JpaRepository<ItemPedido, Long> {
    @EntityGraph(attributePaths = "produto")
    Optional<ItemPedido> findByIdAndPedidoId(long id, long pedidoId);

    @Query("select distinct item.produto.id from ItemPedido item where item.pedido.id = :pedidoId order by item.produto.id")
    List<Long> listarIdsDosProdutos(long pedidoId);
}
