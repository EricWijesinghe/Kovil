-- Seller terms marketing item (optional) can change after consent; keep when it last changed for
-- compliance (opt-in/out date). Existing rows: the choice was made at acceptance.
ALTER TABLE seller_terms_consent ADD COLUMN marketing_changed_at TIMESTAMPTZ;
UPDATE seller_terms_consent SET marketing_changed_at = accepted_at;
ALTER TABLE seller_terms_consent ALTER COLUMN marketing_changed_at SET DEFAULT now();
ALTER TABLE seller_terms_consent ALTER COLUMN marketing_changed_at SET NOT NULL;
