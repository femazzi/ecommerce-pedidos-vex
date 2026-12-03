BEGIN;
ALTER TABLE pedidos
    DROP CONSTRAINT IF EXISTS pedidos_situacao_check,
    ADD CONSTRAINT pedidos_situacao_check CHECK (situacao IN ('ABERTO', 'PAGO', 'ENVIADO', 'ENTREGUE', 'CANCELADO')),
    ADD COLUMN IF NOT EXISTS endereco_entrega TEXT,
    ADD COLUMN IF NOT EXISTS cep_entrega VARCHAR(8) CHECK (cep_entrega ~ '^[0-9]{8}$'),
    ADD COLUMN IF NOT EXISTS assinatura_checkout TEXT,
    ADD COLUMN IF NOT EXISTS pago_em TIMESTAMP,
    ADD COLUMN IF NOT EXISTS enviado_em TIMESTAMP,
    ADD COLUMN IF NOT EXISTS entregue_em TIMESTAMP,
    ADD COLUMN IF NOT EXISTS cancelado_em TIMESTAMP;
COMMIT;
