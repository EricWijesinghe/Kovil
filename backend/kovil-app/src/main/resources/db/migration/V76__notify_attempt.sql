-- One row per (message, channel) attempt, inserted before the provider call. A row that survives a
-- crash means the provider may already have accepted the message, so it is never sent again.
CREATE TABLE notify_attempt (
    message_id  UUID        NOT NULL REFERENCES notify_message(id) ON DELETE CASCADE,
    channel     TEXT        NOT NULL,
    started_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (message_id, channel)
);
