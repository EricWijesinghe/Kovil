-- Standard colour chosen on the seller registration (s-reg-2). Code is one of the ColorStandard codes;
-- name is the seller's free colour name kept as typed. Both NULL until the seller links a colour.
ALTER TABLE products
    ADD COLUMN color_code TEXT CHECK (color_code IN ('black','white','grey','navy','beige','brown','red','pink','blue','green','yellow','ivory')),
    ADD COLUMN color_name TEXT CHECK (char_length(color_name) <= 40),
    ADD CONSTRAINT products_color_pair_check CHECK (color_code IS NOT NULL OR color_name IS NULL);
