-- Exposure blocks issued from the console carry the staff reason; sold-out warnings keep it NULL.
ALTER TABLE seller_penalty ADD COLUMN reason TEXT CHECK (reason IS NULL OR length(reason) <= 500);
