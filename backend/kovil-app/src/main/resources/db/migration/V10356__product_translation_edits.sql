-- products.translations holds the effective text (seller edit wins, else machine text).
-- translation_auto keeps the machine text and translation_edits the seller's text, so a revert
-- to auto and the struck-through auto text on the registration preview both stay available.
ALTER TABLE products
    ADD COLUMN translation_auto  JSONB NOT NULL DEFAULT '{}',
    ADD COLUMN translation_edits JSONB NOT NULL DEFAULT '{}';
