ALTER TABLE pedidos
    DROP CONSTRAINT pedidos_cliente_id_fkey,
    ADD CONSTRAINT pedidos_cliente_id_fkey FOREIGN KEY (cliente_id)
        REFERENCES clientes(id) ON DELETE RESTRICT;

ALTER TABLE itens_pedido
    DROP CONSTRAINT itens_pedido_pedido_id_fkey,
    DROP CONSTRAINT itens_pedido_produto_id_fkey,
    ADD CONSTRAINT itens_pedido_pedido_id_fkey FOREIGN KEY (pedido_id)
        REFERENCES pedidos(id) ON DELETE CASCADE,
    ADD CONSTRAINT itens_pedido_produto_id_fkey FOREIGN KEY (produto_id)
        REFERENCES produtos(id) ON DELETE RESTRICT;
