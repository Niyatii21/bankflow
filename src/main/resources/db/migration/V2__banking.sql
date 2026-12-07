CREATE TABLE accounts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_number VARCHAR(36) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL,
    account_type VARCHAR(20) NOT NULL,
    balance DECIMAL(19,2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_account_customer FOREIGN KEY (customer_id) REFERENCES customers(id),
    CONSTRAINT ck_account_balance CHECK (balance >= 0)
);
CREATE INDEX idx_accounts_customer ON accounts(customer_id);

CREATE TABLE bank_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reference_id VARCHAR(36) NOT NULL UNIQUE,
    transaction_type VARCHAR(20) NOT NULL,
    source_account_id BIGINT,
    target_account_id BIGINT,
    amount DECIMAL(19,2) NOT NULL,
    source_balance_after DECIMAL(19,2),
    target_balance_after DECIMAL(19,2),
    description VARCHAR(255),
    created_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_tx_source FOREIGN KEY (source_account_id) REFERENCES accounts(id),
    CONSTRAINT fk_tx_target FOREIGN KEY (target_account_id) REFERENCES accounts(id),
    CONSTRAINT ck_tx_amount CHECK (amount > 0)
);
CREATE INDEX idx_tx_source ON bank_transactions(source_account_id, created_at, id);
CREATE INDEX idx_tx_target ON bank_transactions(target_account_id, created_at, id);
