-- Idempotencia de POST /integration/purchases (Canal E, compras del sitio externo):
-- un transactionId ya procesado no vuelve a descontar coins ni otorgar cartas.
CREATE TABLE purchase_webhook_events (
    transaction_id VARCHAR(255) PRIMARY KEY,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
