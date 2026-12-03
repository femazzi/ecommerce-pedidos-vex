BEGIN;
ALTER TABLE produtos ADD COLUMN IF NOT EXISTS categoria TEXT NOT NULL DEFAULT 'Sem categoria'
    CHECK (char_length(btrim(categoria)) BETWEEN 1 AND 50);
ALTER TABLE clientes ADD COLUMN IF NOT EXISTS cep VARCHAR(8) CHECK (cep ~ '^[0-9]{8}$');
COMMIT;
