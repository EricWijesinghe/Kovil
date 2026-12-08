-- One payment receipt per order. Replayed payment events hit this index and insert nothing.
CREATE UNIQUE INDEX notify_receipt_once ON notify_message ((variables->>'orderNo'), user_id)
  WHERE template_key = 'ORDER_RECEIPT';
