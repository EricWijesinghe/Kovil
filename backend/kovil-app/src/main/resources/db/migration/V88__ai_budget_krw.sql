-- AI budget in KRW (control center 2.11). Spend is reserved and settled per Seoul month under two
-- scopes: 'ENV' (ai.monthly_budget_krw) and the feature name (ai.features.<feature>.budget_krw).
-- Replaces the token-only counter in ai_budget_month, which nothing reads any more.
ALTER TABLE ai_usage ADD COLUMN cost_krw BIGINT NOT NULL DEFAULT 0 CHECK (cost_krw >= 0);

CREATE TABLE ai_spend_month (
    month_start DATE   NOT NULL,
    scope       TEXT   NOT NULL,
    spent_krw   BIGINT NOT NULL DEFAULT 0 CHECK (spent_krw >= 0),
    PRIMARY KEY (month_start, scope)
);

DROP TABLE IF EXISTS ai_budget_month;
