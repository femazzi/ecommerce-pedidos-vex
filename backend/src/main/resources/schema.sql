CREATE TABLE produtos (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo TEXT NOT NULL UNIQUE CHECK (btrim(codigo) <> ''),
    nome TEXT NOT NULL CHECK (btrim(nome) <> ''),
    descricao TEXT NOT NULL DEFAULT '',
    categoria TEXT NOT NULL DEFAULT 'Sem categoria' CHECK (char_length(btrim(categoria)) BETWEEN 1 AND 50),
    preco DECIMAL NOT NULL CHECK (preco > 0 AND preco < 'Infinity'::numeric),
    estoque INTEGER NOT NULL CHECK (estoque >= 0),
    ativo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE clientes (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cpf VARCHAR(11) NOT NULL UNIQUE CHECK (cpf ~ '^[0-9]{11}$'),
    nome TEXT NOT NULL CHECK (btrim(nome) <> ''),
    email TEXT NOT NULL CHECK (btrim(email) <> ''),
    telefone TEXT NOT NULL CHECK (btrim(telefone) <> ''),
    endereco TEXT NOT NULL CHECK (btrim(endereco) <> ''),
    cep VARCHAR(8) CHECK (cep ~ '^[0-9]{8}$')
);

CREATE TABLE pedidos (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    numero TEXT NOT NULL UNIQUE CHECK (btrim(numero) <> ''),
    cliente_id BIGINT NOT NULL REFERENCES clientes(id) ON DELETE RESTRICT,
    criado_em TIMESTAMP NOT NULL,
    situacao VARCHAR(16) NOT NULL CHECK (situacao IN ('ABERTO', 'PAGO', 'ENVIADO', 'ENTREGUE', 'CANCELADO')),
    metodo_pagamento TEXT,
    comprovante TEXT,
    endereco_entrega TEXT,
    cep_entrega VARCHAR(8) CHECK (cep_entrega ~ '^[0-9]{8}$'),
    assinatura_checkout TEXT,
    pago_em TIMESTAMP,
    enviado_em TIMESTAMP,
    entregue_em TIMESTAMP,
    cancelado_em TIMESTAMP
);

CREATE TABLE itens_pedido (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    pedido_id BIGINT NOT NULL REFERENCES pedidos(id) ON DELETE CASCADE,
    produto_id BIGINT NOT NULL REFERENCES produtos(id) ON DELETE RESTRICT,
    quantidade INTEGER NOT NULL CHECK (quantidade > 0),
    preco_praticado DECIMAL NOT NULL CHECK (preco_praticado > 0 AND preco_praticado < 'Infinity'::numeric)
);

CREATE INDEX pedidos_cliente_idx ON pedidos (cliente_id);
CREATE INDEX itens_pedido_pedido_idx ON itens_pedido (pedido_id);
CREATE INDEX itens_pedido_produto_idx ON itens_pedido (produto_id);
