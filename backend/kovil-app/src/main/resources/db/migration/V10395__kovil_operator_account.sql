-- KOVIL operator account (A-21): authors seed community posts. Not a login: no identity, no role
-- grant, no phone or email, and SUSPENDED, so no sign-in path can resolve to it.
-- Fixed public id is referenced by OperatorPostService.OPERATOR_PUBLIC_ID.
SET lock_timeout = '3s';

INSERT INTO users (public_id, display_name, locale, role, status, country_code)
SELECT 'c0ffee00-0000-4000-8000-000000000001', 'KOVIL', 'ko', 'CUSTOMER', 'SUSPENDED', 'KR'
 WHERE NOT EXISTS (SELECT 1 FROM users WHERE public_id = 'c0ffee00-0000-4000-8000-000000000001');
