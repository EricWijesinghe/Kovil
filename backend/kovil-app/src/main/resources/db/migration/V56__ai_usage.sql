-- V56: AI token usage per Seoul day and feature (ADR-037 monthly cap per env). Counts only, no prompts.
CREATE TABLE ai_usage (
  usage_date    date        NOT NULL,
  feature       varchar(32) NOT NULL,
  calls         bigint      NOT NULL DEFAULT 0 CHECK (calls >= 0),
  input_tokens  bigint      NOT NULL DEFAULT 0 CHECK (input_tokens >= 0),
  output_tokens bigint      NOT NULL DEFAULT 0 CHECK (output_tokens >= 0),
  PRIMARY KEY (usage_date, feature)
);
