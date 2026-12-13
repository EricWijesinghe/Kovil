-- Return address and return fee are snapshotted when the seller approves a claim (C-57).
ALTER TABLE return_request
  ADD COLUMN return_address TEXT CHECK (char_length(return_address) <= 300),
  ADD COLUMN return_fee_krw BIGINT CHECK (return_fee_krw >= 0);
