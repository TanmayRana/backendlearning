-- ==============================================================================
-- V3: Create appointments table (PostgreSQL / Neon DB compatible)
-- ==============================================================================
CREATE TABLE IF NOT EXISTS appointments (
    id BIGSERIAL PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    notes TEXT,
    appointment_time TIMESTAMPTZ NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_appointment_customer FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE RESTRICT
);

CREATE INDEX IF NOT EXISTS idx_appointment_customer ON appointments (customer_id);
CREATE INDEX IF NOT EXISTS idx_appointment_status ON appointments (status);
CREATE INDEX IF NOT EXISTS idx_appointment_time ON appointments (appointment_time);
CREATE INDEX IF NOT EXISTS idx_appointment_created_at ON appointments (created_at);
