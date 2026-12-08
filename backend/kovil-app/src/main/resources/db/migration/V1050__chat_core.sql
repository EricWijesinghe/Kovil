-- Buyer-seller chat core (C-31). One thread per buyer+seller pair; optional product/order card on the thread.
CREATE TABLE chat_thread (
    id              UUID        PRIMARY KEY,
    buyer_id        BIGINT      NOT NULL REFERENCES users(id),
    seller_id       BIGINT      NOT NULL REFERENCES users(id),
    product_id      BIGINT      REFERENCES products(id),
    order_id        UUID        REFERENCES orders(id),
    last_message_at TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chat_thread_parties UNIQUE (buyer_id, seller_id),
    CONSTRAINT chat_thread_not_self CHECK (buyer_id <> seller_id)
);
CREATE INDEX chat_thread_seller_idx ON chat_thread (seller_id, last_message_at DESC NULLS LAST);

-- seq gives a total order for unread counts; timestamps can tie inside one transaction.
CREATE TABLE chat_message (
    id          UUID        PRIMARY KEY,
    seq         BIGINT      GENERATED ALWAYS AS IDENTITY UNIQUE,
    thread_id   UUID        NOT NULL REFERENCES chat_thread(id),
    sender_id   BIGINT      NOT NULL REFERENCES users(id),
    body        TEXT        NOT NULL CHECK (char_length(body) BETWEEN 1 AND 2000),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX chat_message_thread_idx ON chat_message (thread_id, seq);

CREATE TABLE chat_read (
    thread_id       UUID    NOT NULL REFERENCES chat_thread(id),
    user_id         BIGINT  NOT NULL REFERENCES users(id),
    last_read_seq   BIGINT  NOT NULL DEFAULT 0,
    PRIMARY KEY (thread_id, user_id)
);

INSERT INTO permission (code, description) VALUES
    ('chat:read',  'Buyer or seller: list and read own chat threads'),
    ('chat:write', 'Buyer or seller: open a thread, send messages, mark read')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'chat:read'),
    ('CUSTOMER', 'chat:write'),
    ('SELLER',   'chat:read'),
    ('SELLER',   'chat:write')
ON CONFLICT (role, permission) DO NOTHING;
