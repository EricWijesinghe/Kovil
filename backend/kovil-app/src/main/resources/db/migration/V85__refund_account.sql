-- V85: refund account of a virtual-account cancel, sealed with FieldCipher (Toss needs it). Forward-only.
ALTER TABLE payment_refund ADD COLUMN refund_account_enc BYTEA;
