-- V89: refund account a virtual-account return is refunded to, sealed with FieldCipher. Forward-only.
ALTER TABLE return_request ADD COLUMN refund_account_enc BYTEA;
