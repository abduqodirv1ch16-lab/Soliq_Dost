CREATE TABLE IF NOT EXISTS transactions (
                                            id BIGSERIAL PRIMARY KEY,
                                            business_id BIGINT NOT NULL,
                                            type VARCHAR(20) NOT NULL CHECK (type IN ('INCOME', 'EXPENSE')),
                                            amount NUMERIC(18, 2) NOT NULL CHECK (amount >= 0),
                                            category_id BIGINT NOT NULL REFERENCES categories(id),
                                            tx_date DATE NOT NULL,
                                            note VARCHAR(500),
                                            deleted_at TIMESTAMP,
                                            created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_transactions_business_date
    ON transactions (business_id, tx_date);