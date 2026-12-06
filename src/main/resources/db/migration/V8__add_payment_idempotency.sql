ALTER TABLE payments
    ADD COLUMN idempotency_key UUID,
    ADD COLUMN request_hash VARCHAR(64),
    ADD CONSTRAINT uq_payment_invoice_idempotency UNIQUE (invoice_id, idempotency_key),
    ADD CONSTRAINT ck_payment_idempotency_hash CHECK ((idempotency_key IS NULL) = (request_hash IS NULL));
