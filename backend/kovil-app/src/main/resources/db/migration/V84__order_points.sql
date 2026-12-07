-- V84: loyalty points spent at checkout reduce the order total (1 point = KRW 1). Forward-only.
ALTER TABLE orders ADD COLUMN points_krw BIGINT NOT NULL DEFAULT 0 CHECK (points_krw >= 0);
-- Replace the unnamed total check by its definition, so the constraint name does not matter.
DO $$
DECLARE
    v_name TEXT;
BEGIN
    SELECT conname INTO v_name FROM pg_constraint
     WHERE conrelid = 'orders'::regclass AND contype = 'c' AND pg_get_constraintdef(oid) LIKE '%total_krw%';
    EXECUTE format('ALTER TABLE orders DROP CONSTRAINT %I', v_name);
END $$;
ALTER TABLE orders ADD CONSTRAINT orders_total_check
    CHECK (total_krw = items_krw - discount_krw - points_krw + shipping_krw);
