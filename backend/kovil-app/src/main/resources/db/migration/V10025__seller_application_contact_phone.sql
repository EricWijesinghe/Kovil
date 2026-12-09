-- S-01 application fields the service plan requires: contact person phone (sealed, like the other contact
-- data) and the integrated management solution in use (phase-2 integration input, plaintext).
ALTER TABLE seller_application
    ADD COLUMN contact_phone_enc  BYTEA,
    ADD COLUMN integration_solution TEXT CHECK (char_length(integration_solution) <= 100);
