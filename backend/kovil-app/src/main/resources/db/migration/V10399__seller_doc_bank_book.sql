-- 통장 사본 (bank-book copy) is the third onboarding document in the company prototype.

ALTER TABLE seller_application_document DROP CONSTRAINT seller_application_document_doc_type_check;
ALTER TABLE seller_application_document
    ADD CONSTRAINT seller_application_document_doc_type_check
    CHECK (doc_type IN ('BUSINESS_REG','SALES_REG','BANK_BOOK'));
