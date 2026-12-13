SET lock_timeout = '3s';

-- Characters sent to the translation provider per Seoul month (benefits policy: 관-07 cost tile).
CREATE TABLE translation_usage (
    usage_month  TEXT   PRIMARY KEY CHECK (usage_month ~ '^[0-9]{4}-[0-9]{2}$'),
    chars_sent   BIGINT NOT NULL DEFAULT 0 CHECK (chars_sent >= 0)
);
