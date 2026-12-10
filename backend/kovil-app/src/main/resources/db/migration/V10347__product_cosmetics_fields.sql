-- Cosmetics registration: minimum remaining shelf life (months at sale) and responsible seller (책임판매업자).
ALTER TABLE products
    ADD COLUMN shelf_life_months INTEGER CHECK (shelf_life_months BETWEEN 0 AND 120),
    ADD COLUMN responsible_seller TEXT CHECK (char_length(responsible_seller) <= 100);
