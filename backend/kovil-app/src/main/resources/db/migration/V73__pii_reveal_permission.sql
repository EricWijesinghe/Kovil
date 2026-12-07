-- V73: support:pii:reveal gates the console PII reveal (audited, step-up). ADMIN and DEVELOPER only; STAFF cannot reveal.
INSERT INTO permission (code, description) VALUES
    ('support:pii:reveal', 'Reveal unmasked contact fields of a user (audited, step-up required)');

INSERT INTO role_permission (role, permission) VALUES
    ('ADMIN', 'support:pii:reveal'),
    ('DEVELOPER', 'support:pii:reveal');
