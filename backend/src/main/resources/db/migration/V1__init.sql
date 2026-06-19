CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE
);

CREATE TABLE trades (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    symbol VARCHAR(20) NOT NULL,
    trade_type VARCHAR(10) NOT NULL,
    quantity INTEGER NOT NULL,
    price DECIMAL(12, 2) NOT NULL,
    executed_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_trades_user_executed ON trades(user_id, executed_at);
CREATE INDEX idx_trades_user_symbol ON trades(user_id, symbol);

CREATE TABLE positions (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    symbol VARCHAR(20) NOT NULL,
    quantity INTEGER NOT NULL,
    average_price DECIMAL(12, 2) NOT NULL,
    UNIQUE (user_id, symbol)
);

CREATE TABLE report_jobs (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    report_type VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    file_path VARCHAR(500),
    error_message TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_report_jobs_user ON report_jobs(user_id);

INSERT INTO users (id, email) VALUES (1, 'demo@posttrade.local');

INSERT INTO trades (user_id, symbol, trade_type, quantity, price, executed_at) VALUES
    (1, 'INFY', 'BUY', 10, 1500.00, '2025-01-05 10:00:00'),
    (1, 'INFY', 'SELL', 5, 1600.00, '2025-01-15 11:00:00'),
    (1, 'TCS', 'BUY', 5, 3800.00, '2025-01-10 09:30:00'),
    (1, 'TCS', 'SELL', 5, 3900.00, '2025-02-01 14:00:00'),
    (1, 'RELIANCE', 'BUY', 8, 2500.00, '2025-02-05 10:15:00'),
    (1, 'RELIANCE', 'SELL', 3, 2400.00, '2025-02-20 15:30:00');

INSERT INTO positions (user_id, symbol, quantity, average_price) VALUES
    (1, 'INFY', 5, 1500.00),
    (1, 'RELIANCE', 5, 2500.00);
