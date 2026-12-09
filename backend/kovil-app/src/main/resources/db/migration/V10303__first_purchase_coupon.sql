SET lock_timeout = '3s';

-- First-purchase coupon (benefits policy). Rate, cap and minimum are read from settings when applied
-- (PromoService.withPolicy); the row holds the default terms only. No total quota, one use per account.
INSERT INTO promo_coupon (id, code_hash, name, funding, kind, percent, cap_krw, min_spend_krw,
                          starts_at, ends_at, per_user_limit)
VALUES ('0196f000-0000-7000-8000-00000000c014',
        encode(sha256(convert_to('KOVIL-FIRST-PURCHASE', 'UTF8')), 'hex'),
        'First purchase: 5% off, up to 5,000 KRW', 'PLATFORM', 'PERCENT', 5, 5000, 30000,
        '2026-01-01T00:00:00Z', '2030-12-31T23:59:59Z', 1)
ON CONFLICT (id) DO NOTHING;
