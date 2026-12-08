-- 1. Cadastro e saldo. Rode antes do pedido, após a recusa e após a aprovação.
SELECT codigo, nome, preco, estoque
FROM produtos
WHERE codigo IN ('DEMO-MOU-01', 'DEMO-TEC-02', 'DEMO-HUB-03')
ORDER BY codigo;

SELECT id, nome, email, cep
FROM clientes
WHERE email IN ('ana.demo@example.com', 'lia.demo@example.com')
ORDER BY id;

-- 2. A recusa não cria pedido. Após aprovar, a primeira linha deve estar PAGO.
SELECT p.numero, c.nome AS cliente, p.situacao, p.metodo_pagamento,
       p.comprovante, COUNT(i.id) AS itens_distintos,
       SUM(i.quantidade * i.preco_praticado) AS total
FROM pedidos p
JOIN clientes c ON c.id = p.cliente_id
JOIN itens_pedido i ON i.pedido_id = p.id
WHERE c.email = 'lia.demo@example.com'
GROUP BY p.id, c.nome
ORDER BY p.id DESC;

-- 3. Quantidades e preços praticados do último pedido de Lia Demo.
SELECT pr.codigo, pr.nome, i.quantidade, i.preco_praticado,
       i.quantidade * i.preco_praticado AS subtotal
FROM itens_pedido i
JOIN produtos pr ON pr.id = i.produto_id
WHERE i.pedido_id = (
    SELECT p.id
    FROM pedidos p
    JOIN clientes c ON c.id = p.cliente_id
    WHERE c.email = 'lia.demo@example.com'
    ORDER BY p.id DESC
    LIMIT 1
)
ORDER BY pr.codigo;
