-- Seller-side legal texts (판매자 이용약관, 개인정보 처리 위탁, 교육·프로모션 수신) are published as
-- legal_document rows like the customer documents, so the seller terms screen can show them.
ALTER TABLE legal_document DROP CONSTRAINT IF EXISTS legal_document_kind_check;
ALTER TABLE legal_document ADD CONSTRAINT legal_document_kind_check CHECK (kind IN
    ('TERMS', 'PRIVACY_POLICY', 'MARKETING',
     'SELLER_TERMS', 'SELLER_PERSONAL_DATA', 'SELLER_MARKETING'));
