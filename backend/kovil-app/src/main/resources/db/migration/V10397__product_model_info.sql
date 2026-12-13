SET lock_timeout = '3s';

-- Seller-entered model info (model height, worn size). Optional free text, max 500 chars (validated in ProductDraftValidator).
ALTER TABLE products ADD COLUMN model_info TEXT;
