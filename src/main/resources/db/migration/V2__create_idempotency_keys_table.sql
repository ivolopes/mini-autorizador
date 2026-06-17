CREATE TABLE idempotency_keys (
    id              BIGINT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    idempotency_key VARCHAR(255)    NOT NULL,
    request_path    VARCHAR(255)    NOT NULL,
    response_status INT             NOT NULL,
    response_body   TEXT,
    response_type   VARCHAR(255),
    created_at      DATETIME(6)     NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    expires_at      DATETIME(6)     NOT NULL,
    UNIQUE KEY uidx_idempotency_key_path (idempotency_key, request_path)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_idempotency_expires_at ON idempotency_keys (expires_at);
