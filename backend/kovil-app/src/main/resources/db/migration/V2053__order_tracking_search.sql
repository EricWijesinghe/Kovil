-- V2053: tracking-number lookup for staff order search and the invoice anomaly monitor. Forward-only.
SET lock_timeout = '3s';

CREATE INDEX seller_orders_tracking_no ON seller_orders (tracking_no) WHERE tracking_no IS NOT NULL;
