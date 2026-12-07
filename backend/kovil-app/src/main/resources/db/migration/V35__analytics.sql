-- V35: first-party analytics (F16-01..02). Raw events are monthly-partitioned; KPIs are materialized
-- views refreshed concurrently by AnalyticsRefreshJob. Payloads are typed columns only (no free text).
SET lock_timeout = '3s';

CREATE TABLE analytics_event (
    id           UUID        NOT NULL,
    occurred_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    event_type   TEXT        NOT NULL CHECK (event_type IN ('PRODUCT_VIEW','ADD_TO_CART','CHECKOUT_START','PURCHASE')),
    source       TEXT        NOT NULL CHECK (source IN ('CLIENT','SERVER')),
    anon_id      UUID,
    click_id     UUID,
    product_id   BIGINT,
    order_id     UUID,
    amount_krw   BIGINT      CHECK (amount_krw IS NULL OR amount_krw >= 0),
    PRIMARY KEY (id, occurred_at),
    -- Client events are anonymous, consent-gated, and limited to browse/cart steps.
    CONSTRAINT analytics_event_client_shape CHECK (
        (source = 'SERVER' AND anon_id IS NULL AND click_id IS NULL)
        OR (source = 'CLIENT' AND anon_id IS NOT NULL AND event_type IN ('PRODUCT_VIEW','ADD_TO_CART') AND order_id IS NULL AND amount_krw IS NULL)
    ),
    CONSTRAINT analytics_event_product_required CHECK (event_type NOT IN ('PRODUCT_VIEW','ADD_TO_CART') OR product_id IS NOT NULL)
) PARTITION BY RANGE (occurred_at);

CREATE INDEX analytics_event_type_time ON analytics_event (event_type, occurred_at);
CREATE INDEX analytics_event_product   ON analytics_event (product_id, occurred_at) WHERE product_id IS NOT NULL;
CREATE INDEX analytics_event_order     ON analytics_event (order_id, event_type) WHERE order_id IS NOT NULL;

-- Creates monthly partitions from last month through (ahead + 1) months. Idempotent; the daily job calls it.
-- shortcut: DEFAULT partition catches rows for unplanned months; it blocks creating an overlapping monthly partition, so the job must run daily.
CREATE FUNCTION analytics_ensure_partitions(ahead INT) RETURNS VOID LANGUAGE plpgsql AS $$
DECLARE
    first_month DATE := (date_trunc('month', now()) - interval '1 month')::date;
    from_month  DATE;
BEGIN
    FOR i IN 0..(ahead + 1) LOOP
        from_month := (first_month + make_interval(months => i))::date;
        EXECUTE format(
            'CREATE TABLE IF NOT EXISTS %I PARTITION OF analytics_event FOR VALUES FROM (%L) TO (%L)',
            'analytics_event_' || to_char(from_month, 'YYYYMM'),
            from_month,
            (from_month + interval '1 month')::date);
    END LOOP;
END $$;

CREATE TABLE analytics_event_default PARTITION OF analytics_event DEFAULT;
SELECT analytics_ensure_partitions(3);

-- Seller KPIs. Days are Seoul calendar days. Seller sales count paid orders (gross of refunds).
CREATE MATERIALIZED VIEW mv_seller_sales_daily AS
SELECT (o.paid_at AT TIME ZONE 'Asia/Seoul')::date AS day,
       so.seller_id,
       COUNT(*)                         AS orders,
       COALESCE(SUM(so.subtotal_krw), 0) AS gmv_krw
  FROM seller_orders so
  JOIN orders o ON o.id = so.order_id
 WHERE o.paid_at IS NOT NULL
 GROUP BY 1, 2
WITH DATA;
CREATE UNIQUE INDEX mv_seller_sales_daily_key ON mv_seller_sales_daily (day, seller_id);

-- Seller traffic, attributed to the seller through the product. Product-to-seller changes are not
-- reflected until the next refresh; sellers do not move products between accounts.
CREATE MATERIALIZED VIEW mv_seller_traffic_daily AS
SELECT (e.occurred_at AT TIME ZONE 'Asia/Seoul')::date AS day,
       p.seller_id,
       COUNT(*) FILTER (WHERE e.event_type = 'PRODUCT_VIEW') AS product_views,
       COUNT(*) FILTER (WHERE e.event_type = 'ADD_TO_CART')  AS add_to_carts
  FROM analytics_event e
  JOIN products p ON p.id = e.product_id
 WHERE e.event_type IN ('PRODUCT_VIEW','ADD_TO_CART')
 GROUP BY 1, 2
WITH DATA;
CREATE UNIQUE INDEX mv_seller_traffic_daily_key ON mv_seller_traffic_daily (day, seller_id);

-- Ops KPIs, cohorted by the day the order was placed.
CREATE MATERIALIZED VIEW mv_ops_order_daily AS
SELECT (created_at AT TIME ZONE 'Asia/Seoul')::date AS day,
       COUNT(*)                                       AS placed,
       COUNT(paid_at)                                 AS paid,
       COUNT(cancelled_at)                            AS cancelled,
       COALESCE(SUM(total_krw) FILTER (WHERE paid_at IS NOT NULL), 0) AS paid_gmv_krw
  FROM orders
 GROUP BY 1
WITH DATA;
CREATE UNIQUE INDEX mv_ops_order_daily_key ON mv_ops_order_daily (day);

-- Console funnel: events and distinct anonymous sessions per step per day.
CREATE MATERIALIZED VIEW mv_funnel_daily AS
SELECT (occurred_at AT TIME ZONE 'Asia/Seoul')::date AS day,
       event_type,
       COUNT(*)                   AS events,
       COUNT(DISTINCT anon_id)    AS sessions
  FROM analytics_event
 GROUP BY 1, 2
WITH DATA;
CREATE UNIQUE INDEX mv_funnel_daily_key ON mv_funnel_daily (day, event_type);

INSERT INTO permission (code, description) VALUES
    ('analytics:read',        'Console: funnel and ops KPI dashboards'),
    ('seller:analytics:read', 'Seller: own sales and traffic KPIs')
ON CONFLICT (code) DO NOTHING;

INSERT INTO role_permission (role, permission) VALUES
    ('STAFF',     'analytics:read'),
    ('ADMIN',     'analytics:read'),
    ('DEVELOPER', 'analytics:read'),
    ('SELLER',    'seller:analytics:read'),
    ('DEVELOPER', 'seller:analytics:read')
ON CONFLICT (role, permission) DO NOTHING;
