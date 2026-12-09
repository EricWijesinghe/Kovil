-- Shipping-delay notice (C-49). Set once when the dispatch deadline passes with no invoice, so the buyer is told once.
ALTER TABLE seller_orders ADD COLUMN delay_noticed_at TIMESTAMPTZ;
