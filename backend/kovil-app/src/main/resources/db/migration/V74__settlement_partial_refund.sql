-- H4: partial return refunds reverse the seller payable proportionally. Cumulative amounts per line;
-- the line is REVERSED once refunded_payable_krw + refunded_fee_krw reaches gross_krw.
ALTER TABLE seller_settlement
    ADD COLUMN refunded_payable_krw BIGINT NOT NULL DEFAULT 0 CHECK (refunded_payable_krw >= 0),
    ADD COLUMN refunded_fee_krw     BIGINT NOT NULL DEFAULT 0 CHECK (refunded_fee_krw >= 0),
    ADD CONSTRAINT seller_settlement_refund_bounds CHECK (
        refunded_payable_krw <= payable_krw AND refunded_fee_krw <= commission_krw + pg_fee_krw);
