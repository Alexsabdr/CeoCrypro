DROP TABLE IF EXISTS ticket_messages CASCADE;
DROP TABLE IF EXISTS support_tickets CASCADE;
DROP TABLE IF EXISTS p2p_offers CASCADE;
DROP TABLE IF EXISTS positions CASCADE;
DROP TABLE IF EXISTS trades CASCADE;
DROP TABLE IF EXISTS transfers CASCADE;
DROP TABLE IF EXISTS watchlist CASCADE;
DROP TABLE IF EXISTS wallets CASCADE;
DROP TABLE IF EXISTS blocks CASCADE;
DROP TABLE IF EXISTS recovery_words CASCADE;
DROP TABLE IF EXISTS coins CASCADE;
DROP TABLE IF EXISTS files CASCADE;
DROP TABLE IF EXISTS users CASCADE;


CREATE TABLE users (
    id            BIGSERIAL    PRIMARY KEY,
    username      VARCHAR(32)  NOT NULL UNIQUE,
    first_name    VARCHAR(64)  NOT NULL,
    last_name     VARCHAR(64)  NOT NULL,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(60)  NOT NULL,
    recovery_hash VARCHAR(60),
    role          VARCHAR(10)  NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'ADMIN')),
    blocked       BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMP    NOT NULL DEFAULT now(),
    last_login_at TIMESTAMP,
    address       VARCHAR(64)  GENERATED ALWAYS AS
                      ('ceo' || substr(encode(sha256(('ceocrypto:' || id::text)::bytea), 'hex'), 1, 40)) STORED UNIQUE
);

CREATE TABLE files (
    id            BIGSERIAL    PRIMARY KEY,
    owner_id      BIGINT       NOT NULL REFERENCES users(id),
    original_name VARCHAR(255) NOT NULL,
    storage_name  VARCHAR(64)  NOT NULL UNIQUE,
    content_type  VARCHAR(100) NOT NULL,
    size          BIGINT       NOT NULL CHECK (size > 0),
    created_at    TIMESTAMP    NOT NULL DEFAULT now()
);

ALTER TABLE users ADD COLUMN avatar_file_id BIGINT REFERENCES files(id) ON DELETE SET NULL;

CREATE TABLE coins (
    id           BIGSERIAL      PRIMARY KEY,
    symbol       VARCHAR(10)    NOT NULL UNIQUE,
    name         VARCHAR(64)    NOT NULL,
    description  TEXT,
    icon_file_id BIGINT         REFERENCES files(id) ON DELETE SET NULL,
    price        NUMERIC(20, 8) NOT NULL CHECK (price > 0),
    volatility   NUMERIC(6, 4)  NOT NULL DEFAULT 0.01 CHECK (volatility >= 0 AND volatility <= 0.5),
    active       BOOLEAN        NOT NULL DEFAULT TRUE
);

CREATE TABLE recovery_words (
    id   SERIAL      PRIMARY KEY,
    word VARCHAR(32) NOT NULL UNIQUE
);

CREATE TABLE blocks (
    id         BIGSERIAL PRIMARY KEY,
    prev_hash  CHAR(64)  NOT NULL,
    hash       CHAR(64)  NOT NULL UNIQUE,
    nonce      BIGINT    NOT NULL,
    created_at BIGINT    NOT NULL
);

CREATE TABLE wallets (
    user_id BIGINT         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    coin_id BIGINT         NOT NULL REFERENCES coins(id),
    amount  NUMERIC(30, 8) NOT NULL DEFAULT 0 CHECK (amount >= 0),
    PRIMARY KEY (user_id, coin_id)
);

CREATE TABLE watchlist (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    coin_id BIGINT NOT NULL REFERENCES coins(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, coin_id)
);

CREATE TABLE trades (
    id         BIGSERIAL      PRIMARY KEY,
    user_id    BIGINT         NOT NULL REFERENCES users(id),
    coin_id    BIGINT         NOT NULL REFERENCES coins(id),
    side       VARCHAR(4)     NOT NULL CHECK (side IN ('BUY', 'SELL')),
    amount     NUMERIC(30, 8) NOT NULL CHECK (amount > 0),
    price      NUMERIC(20, 8) NOT NULL CHECK (price > 0),
    created_at BIGINT         NOT NULL
);

CREATE TABLE positions (
    id          BIGSERIAL      PRIMARY KEY,
    user_id     BIGINT         NOT NULL REFERENCES users(id),
    coin_id     BIGINT         NOT NULL REFERENCES coins(id),
    side        VARCHAR(5)     NOT NULL CHECK (side IN ('LONG', 'SHORT')),
    leverage    INT            NOT NULL CHECK (leverage BETWEEN 1 AND 20),
    margin      NUMERIC(30, 8) NOT NULL CHECK (margin > 0),
    entry_price NUMERIC(20, 8) NOT NULL CHECK (entry_price > 0),
    status      VARCHAR(10)    NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CLOSED', 'LIQUIDATED')),
    close_price NUMERIC(20, 8),
    opened_at   TIMESTAMP      NOT NULL DEFAULT now(),
    closed_at   TIMESTAMP
);

CREATE TABLE transfers (
    id           BIGSERIAL      PRIMARY KEY,
    from_user_id BIGINT         NOT NULL REFERENCES users(id),
    to_user_id   BIGINT         REFERENCES users(id),
    from_address VARCHAR(64)    NOT NULL,
    to_address   VARCHAR(64)    NOT NULL,
    coin_id      BIGINT         NOT NULL REFERENCES coins(id),
    amount       NUMERIC(30, 8) NOT NULL CHECK (amount > 0),
    block_id     BIGINT         REFERENCES blocks(id),
    created_at   BIGINT         NOT NULL,
    CHECK (from_address <> to_address)
);

CREATE TABLE p2p_offers (
    id           BIGSERIAL      PRIMARY KEY,
    maker_id     BIGINT         NOT NULL REFERENCES users(id),
    taker_id     BIGINT         REFERENCES users(id),
    coin_id      BIGINT         NOT NULL REFERENCES coins(id),
    side         VARCHAR(4)     NOT NULL CHECK (side IN ('BUY', 'SELL')),
    amount       NUMERIC(30, 8) NOT NULL CHECK (amount > 0),
    price        NUMERIC(20, 8) NOT NULL CHECK (price > 0),
    status       VARCHAR(10)    NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'COMPLETED', 'CANCELLED')),
    created_at   TIMESTAMP      NOT NULL DEFAULT now(),
    completed_at TIMESTAMP,
    CHECK (taker_id IS NULL OR taker_id <> maker_id)



);

CREATE TABLE support_tickets (
                                 id         BIGSERIAL    PRIMARY KEY,
                                 user_id    BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                                 subject    VARCHAR(128) NOT NULL,
                                 status     VARCHAR(10)  NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'ANSWERED', 'CLOSED')),
                                 created_at TIMESTAMP    NOT NULL DEFAULT now(),
                                 closed_at  TIMESTAMP
);

CREATE TABLE ticket_messages (
                                 id         BIGSERIAL PRIMARY KEY,
                                 ticket_id  BIGINT    NOT NULL REFERENCES support_tickets(id) ON DELETE CASCADE,
                                 sender_id  BIGINT    NOT NULL REFERENCES users(id),
                                 file_id    BIGINT    REFERENCES files(id) ON DELETE SET NULL,
                                 text       TEXT      NOT NULL,
                                 created_at TIMESTAMP NOT NULL DEFAULT now()
);



CREATE INDEX idx_trades_user      ON trades (user_id);
CREATE INDEX idx_positions_user   ON positions (user_id, status);
CREATE INDEX idx_transfers_block  ON transfers (block_id);
CREATE INDEX idx_transfers_from   ON transfers (from_address);
CREATE INDEX idx_transfers_to     ON transfers (to_address);
CREATE INDEX idx_files_owner      ON files (owner_id);
CREATE INDEX idx_tickets_user           ON support_tickets (user_id, status);
CREATE INDEX idx_ticket_messages_ticket ON ticket_messages (ticket_id, id);
create index if not exists idx_positions_open on positions (id) where status = 'OPEN';
create index if not exists idx_positions_user_status_opened on positions (user_id, status, opened_at desc, id desc);
create index if not exists idx_positions_user_closed on positions (user_id, closed_at desc, id desc) where status <> 'OPEN';
CREATE INDEX idx_p2p_offers_open ON p2p_offers (coin_id, side, created_at DESC) WHERE status = 'OPEN';
CREATE INDEX idx_p2p_offers_maker ON p2p_offers (maker_id, created_at DESC);
CREATE INDEX idx_p2p_offers_taker ON p2p_offers (taker_id, created_at DESC) WHERE taker_id IS NOT NULL;

INSERT INTO coins (symbol, name, description, price, volatility)
VALUES ('USDT', 'Tether', 'Виртуальный доллар симулятора', 1, 0)
    ON CONFLICT (symbol) DO NOTHING;