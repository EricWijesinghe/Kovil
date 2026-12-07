-- V10: cart and inventory with 15-min stock holds (P3, E05/E06). Forward-only.
-- Internal keys stay BIGINT; user-facing rows carry public_id UUID (UUIDv7 from the app).
SET lock_timeout = '3s';

CREATE TABLE cart (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id  UUID DEFAULT gen_random_uuid()        NOT NULL UNIQUE,
    user_id    BIGINT      NOT NULL UNIQUE REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE cart_item (
    cart_id  BIGINT      NOT NULL REFERENCES cart(id) ON DELETE CASCADE,
    sku_id   BIGINT      NOT NULL REFERENCES product_variant(id),
    qty      INT         NOT NULL CHECK (qty BETWEEN 1 AND 99),
    added_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (cart_id, sku_id)
);

-- on_hand is the physical count; reserved is the sum of HELD stock. Never oversell:
-- reserved <= on_hand is enforced here, and holds are taken with a conditional UPDATE.
CREATE TABLE inventory_level (
    sku_id   BIGINT PRIMARY KEY REFERENCES product_variant(id) ON DELETE CASCADE,
    on_hand  INT NOT NULL DEFAULT 0 CHECK (on_hand >= 0),
    reserved INT NOT NULL DEFAULT 0 CHECK (reserved >= 0),
    CHECK (reserved <= on_hand)
);
INSERT INTO inventory_level (sku_id, on_hand) SELECT id, stock FROM product_variant;

-- Every new variant gets a level row so reservations never miss a SKU.
CREATE FUNCTION inventory_level_seed() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    INSERT INTO inventory_level (sku_id, on_hand) VALUES (NEW.id, NEW.stock)
    ON CONFLICT (sku_id) DO NOTHING;
    RETURN NEW;
END;
$$;
CREATE TRIGGER product_variant_inventory_seed
    AFTER INSERT ON product_variant
    FOR EACH ROW EXECUTE FUNCTION inventory_level_seed();

-- One row per (order, sku). HELD until payment commits or the 15-min TTL releases it.
CREATE TABLE stock_reservation (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id   UUID        NOT NULL,
    sku_id     BIGINT      NOT NULL REFERENCES product_variant(id),
    qty        INT         NOT NULL CHECK (qty BETWEEN 1 AND 99),
    state      TEXT        NOT NULL DEFAULT 'HELD' CHECK (state IN ('HELD','COMMITTED','RELEASED')),
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (order_id, sku_id)
);
CREATE INDEX stock_reservation_expiry ON stock_reservation (expires_at) WHERE state = 'HELD';

INSERT INTO permission (code, description) VALUES
    ('cart:write', 'Read and edit own cart')
ON CONFLICT (code) DO NOTHING;
INSERT INTO role_permission (role, permission) VALUES
    ('CUSTOMER', 'cart:write')
ON CONFLICT (role, permission) DO NOTHING;
