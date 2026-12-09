-- Seller terms and fee notice agreement (S-03). One row per user: the latest agreed versions.
-- Versions must match the constants in seller.internal.SellerTerms when agreed.
CREATE TABLE seller_terms_agreement (
    user_id            BIGINT      PRIMARY KEY REFERENCES users(id),
    terms_version      TEXT        NOT NULL,
    fee_notice_version TEXT        NOT NULL,
    agreed_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);
