-- V94: fashion category taxonomy and photo-circle navigation data (C-MVP-20, issue 301).
-- Adds the cover photo key used by category circles, then seeds the missing Knit, Pants and Skirts
-- children of the clothes root and the Outer sub categories. Existing slugs are left untouched.
SET lock_timeout = '3s';

ALTER TABLE categories ADD COLUMN IF NOT EXISTS cover_image_key TEXT;

INSERT INTO categories (public_id, parent_id, slug, names, icon, sort)
SELECT gen_random_uuid(), p.id, v.slug, v.names::jsonb, 'shirt', v.sort
FROM categories p
CROSS JOIN (VALUES
    ('knit',   '{"en":"Knit","ko":"니트"}',     8),
    ('pants',  '{"en":"Pants","ko":"바지"}',    9),
    ('skirts', '{"en":"Skirts","ko":"치마"}',   10)
) AS v(slug, names, sort)
WHERE p.slug = 'clothes'
ON CONFLICT (slug) DO NOTHING;

INSERT INTO categories (public_id, parent_id, slug, names, icon, sort)
SELECT gen_random_uuid(), p.id, v.slug, v.names::jsonb, 'shirt', v.sort
FROM categories p
CROSS JOIN (VALUES
    ('coats',    '{"en":"Coats","ko":"코트"}',       1),
    ('jackets',  '{"en":"Jackets","ko":"재킷"}',     2),
    ('padding',  '{"en":"Padding","ko":"패딩"}',     3),
    ('blazers',  '{"en":"Blazers","ko":"블레이저"}', 4),
    ('fleece',   '{"en":"Fleece","ko":"플리스"}',    5),
    ('vests',    '{"en":"Vests","ko":"조끼"}',       6),
    ('trench',   '{"en":"Trench","ko":"트렌치"}',    7)
) AS v(slug, names, sort)
WHERE p.slug = 'outer'
ON CONFLICT (slug) DO NOTHING;
