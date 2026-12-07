-- Transactional outbox for SQS fan-out of Modulith events, plus consumer-side dedupe.
-- A row is written in the publisher's transaction; the worker relay sends it and retries with backoff.
CREATE TABLE event_outbox (
  id              UUID PRIMARY KEY,
  consumer        TEXT NOT NULL,
  queue_url       TEXT NOT NULL,
  event_type      TEXT NOT NULL,
  envelope        JSONB NOT NULL,
  status          TEXT NOT NULL DEFAULT 'QUEUED' CHECK (status IN ('QUEUED', 'SENT', 'DLQ')),
  attempts        INT NOT NULL DEFAULT 0,
  next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  last_error      TEXT,
  created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
  sent_at         TIMESTAMPTZ
);
CREATE INDEX event_outbox_due_idx ON event_outbox (next_attempt_at) WHERE status = 'QUEUED';

-- Idempotent consumers: one row per (consumer, message) once its handler committed.
CREATE TABLE processed_message (
  consumer     TEXT NOT NULL,
  message_id   UUID NOT NULL,
  processed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  PRIMARY KEY (consumer, message_id)
);
