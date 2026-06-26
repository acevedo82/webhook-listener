CREATE TABLE IF NOT EXISTS webhook_request (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    received_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    remote_addr VARCHAR(64),
    query       VARCHAR(2048),
    headers     CLOB,
    body        CLOB
);
