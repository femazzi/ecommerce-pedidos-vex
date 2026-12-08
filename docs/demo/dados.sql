BEGIN;

DO $$
BEGIN
    IF current_database() <> 'vex_demo' THEN
        RAISE EXCEPTION 'Use o banco isolado vex_demo para carregar os dados da apresentação.';
    END IF;
END;
$$;

INSERT INTO produtos (codigo, nome, descricao, categoria, preco, estoque)
VALUES
    ('DEMO-MOU-01', 'Mouse sem fio', 'Mouse compacto para a demonstração.', 'Periféricos', 79.90, 10),
    ('DEMO-TEC-02', 'Teclado mecânico', 'Teclado compacto para a demonstração.', 'Periféricos', 129.90, 8)
ON CONFLICT (codigo) DO NOTHING;

INSERT INTO clientes (cpf, nome, email, telefone, endereco, cep)
VALUES ('52998224725', 'Ana Demo', 'ana.demo@example.com', '16000000000', 'Rua Fictícia, 10', '13560001')
ON CONFLICT (cpf) DO NOTHING;

COMMIT;
