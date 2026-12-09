-- S-01 application form: the account contact phone (sealed like the other contacts), the integrated
-- management solution used for the second-phase integration order, and the bank-account copy upload.
ALTER TABLE seller_application
    ADD COLUMN contact_phone_enc  BYTEA,
    ADD COLUMN integration_solution TEXT CHECK (integration_solution IN ('SABANGNET','NONE','OTHER'));

ALTER TABLE seller_application_document DROP CONSTRAINT seller_application_document_doc_type_check;
ALTER TABLE seller_application_document ADD CONSTRAINT seller_application_document_doc_type_check
    CHECK (doc_type IN ('BUSINESS_REG','SALES_REG','BANK_COPY'));
