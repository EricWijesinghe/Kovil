-- V52: customer support tickets (F-support, FR-CUS-024). Forward-only.
-- Depends on V2/V11 (orders, order_lines), V1 (users), V9 (products). Attachments are object keys
-- under support/{userId}/ validated in the app, so a customer cannot attach another user's upload.
SET lock_timeout = '3s';

CREATE TABLE support_case (
    id                    UUID        PRIMARY KEY,
    requester_id          BIGINT      NOT NULL REFERENCES users(id),
    source                TEXT        NOT NULL CHECK (source IN ('ORDER','PRODUCT','GENERAL')),
    category              TEXT        NOT NULL CHECK (category IN ('ORDER','DELIVERY','RETURN_EXCHANGE','PAYMENT','PRODUCT','ACCOUNT','OTHER')),
    subject               TEXT        NOT NULL CHECK (char_length(subject) BETWEEN 1 AND 200),
    order_id              UUID        REFERENCES orders(id),
    product_id            BIGINT      REFERENCES products(id),
    status                TEXT        NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN','IN_PROGRESS','WAITING_CUSTOMER','RESOLVED','CLOSED')),
    assignee_id           BIGINT      REFERENCES users(id),
    first_response_due_at TIMESTAMPTZ NOT NULL,
    resolution_due_at     TIMESTAMPTZ NOT NULL,
    first_responded_at    TIMESTAMPTZ,
    resolved_at           TIMESTAMPTZ,
    created_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT support_case_source_ref CHECK (
        (source = 'ORDER'   AND order_id   IS NOT NULL AND product_id IS NULL) OR
        (source = 'PRODUCT' AND product_id IS NOT NULL AND order_id   IS NULL) OR
        (source = 'GENERAL' AND order_id   IS NULL     AND product_id IS NULL)),
    CONSTRAINT support_case_resolution CHECK (status NOT IN ('RESOLVED','CLOSED') OR resolved_at IS NOT NULL)
);
CREATE INDEX support_case_requester_idx ON support_case (requester_id, created_at DESC);
CREATE INDEX support_case_queue_idx ON support_case (status, first_response_due_at);
CREATE INDEX support_case_assignee_idx ON support_case (assignee_id, status) WHERE assignee_id IS NOT NULL;

CREATE TABLE support_case_message (
    id           UUID        PRIMARY KEY,
    ticket_id    UUID        NOT NULL REFERENCES support_case(id) ON DELETE CASCADE,
    author_id    BIGINT      NOT NULL REFERENCES users(id),
    author_side  TEXT        NOT NULL CHECK (author_side IN ('CUSTOMER','STAFF')),
    body         TEXT        NOT NULL CHECK (char_length(body) BETWEEN 1 AND 4000),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX support_case_message_ticket_idx ON support_case_message (ticket_id, created_at);

CREATE TABLE support_case_attachment (
    id          UUID        PRIMARY KEY,
    message_id  UUID        NOT NULL REFERENCES support_case_message(id) ON DELETE CASCADE,
    object_key  TEXT        NOT NULL CHECK (object_key ~ '^support/[A-Za-z0-9._/-]+$' AND char_length(object_key) <= 300),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX support_case_attachment_message_idx ON support_case_attachment (message_id);

INSERT INTO permission (code, description) VALUES
    ('support:ticket:read',  'Customer: read own support tickets'),
    ('support:ticket:write', 'Customer: open a ticket and reply on own tickets'),
    ('admin:support:read',   'Staff: list and read all support tickets'),
    ('admin:support:write',  'Staff: reply, assign and change status of support tickets')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'support:ticket:read'),
    ('CUSTOMER', 'support:ticket:write'),
    ('STAFF',    'admin:support:read'),
    ('STAFF',    'admin:support:write'),
    ('ADMIN',    'admin:support:read'),
    ('ADMIN',    'admin:support:write')
ON CONFLICT (role, permission) DO NOTHING;
