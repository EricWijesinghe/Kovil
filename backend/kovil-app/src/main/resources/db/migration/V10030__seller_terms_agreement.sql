-- Seller terms record (S-03). One current agreement per approved seller; re-agreeing to a newer
-- terms version overwrites it. Required clauses are not stored as flags: a row exists only when all
-- required clauses were accepted at the stated version.
CREATE TABLE seller_terms_agreement (
    user_id            BIGINT      PRIMARY KEY REFERENCES users(id),
    terms_version      TEXT        NOT NULL,
    fee_notice_version TEXT        NOT NULL,
    marketing_opt_in   BOOLEAN     NOT NULL DEFAULT false,
    agreed_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);
