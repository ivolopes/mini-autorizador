CREATE TABLE transactions (
    id              BIGINT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    card_number     VARCHAR(16)     NOT NULL,
    amount          DECIMAL(19, 2)  NOT NULL,
    status          VARCHAR(20)     NOT NULL,   -- APPROVED | DENIED
    denial_reason   VARCHAR(30),                -- CARTAO_INEXISTENTE | SENHA_INVALIDA | SALDO_INSUFICIENTE
    balance_before  DECIMAL(19, 2),
    balance_after   DECIMAL(19, 2),
    client_ip       VARCHAR(45)     NOT NULL,   -- supports IPv6
    user_agent      VARCHAR(512),
    idempotency_key VARCHAR(255),
    created_at      DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_transactions_card_number  ON transactions (card_number);
CREATE INDEX idx_transactions_created_at   ON transactions (created_at);
CREATE INDEX idx_transactions_card_created ON transactions (card_number, created_at);
