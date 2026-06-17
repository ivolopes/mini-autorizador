CREATE TABLE cards (
    id            BIGINT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    card_number   VARCHAR(16)     NOT NULL UNIQUE,
    password_hash VARCHAR(255)    NOT NULL,
    balance       DECIMAL(19, 2)  NOT NULL DEFAULT 500.00,
    version       BIGINT          NOT NULL DEFAULT 0,
    created_at    DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_cards_card_number ON cards (card_number);
