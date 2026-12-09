-- One dispatch-deadline reminder per seller group. Rescans hit this index and insert nothing.
CREATE UNIQUE INDEX notify_seller_deadline_once ON notify_message ((variables->>'sellerOrderId'), user_id)
  WHERE template_key = 'SELLER_SHIP_DEADLINE';
