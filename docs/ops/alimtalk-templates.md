# AlimTalk templates to register (English)

Register each template in the SOLAPI console (Kakao channel, English), get the approved template code,
then store it in the control center under `integrations.solapi.template_codes` as JSON:

```json
{ "en": { "ORDER_SHIPPED": "KA01TP...", "ORDER_PLACED": "KA01TP..." } }
```

Lookup is `template_codes[<language>][<TemplateKey>]` (see `ControlCenterCredentials.alimtalkTemplate`).
A missing code makes the AlimTalk send fail, and the channel chain falls through to email, then SMS.
Users without a Kakao account fail the same way, so no separate Kakao check is needed.

Variables are passed as `#{name}` placeholders. Keep each template's variables in sync with
`TemplateCatalog` before submitting. Kakao reviews templates, so expect a few days' lead time.

| TemplateKey | Purpose | Suggested English body (variables in `#{}`) |
|---|---|---|
| ORDER_PLACED | Order received | Your order #{orderNo} has been placed. Total #{amount}. |
| ORDER_RECEIPT | Payment receipt | Payment of #{amount} for order #{orderNo} is complete. |
| SELLER_NEW_ORDER | Seller: new order | New order #{orderNo}: #{product} #{option}. Confirm by #{deadline} (KST). |
| SELLER_SHIP_DEADLINE | Seller: dispatch due tomorrow | Order #{orderNo}: #{product}. Enter the tracking number by #{deadline} (KST). |
| PAYMENT_CONFIRMED | Payment confirmed | Payment confirmed for order #{orderNo}. |
| ORDER_SHIPPED | Shipped | Order #{orderNo} has shipped. Tracking: #{carrier} #{trackingNo}. |
| ORDER_DELIVERED | Delivered | Order #{orderNo} was delivered. |
| PRICE_PROTECTION_AVAILABLE | Price protection | A price drop on #{productName} qualifies for a refund. |
| WISHLIST_PRICE_DROP | Wishlist price drop | The price of #{productName} dropped. |
| QNA_ANSWERED | Q&A answered | Your question about #{productName} has an answer. |
| VIRTUAL_ACCOUNT_REMINDER | Deposit reminder | Please deposit #{amount} to #{bank} #{accountNo} by #{dueDate}. |
| MARKETING_NOTICE | Marketing (opt-in only) | #{message} Reply STOP to opt out. |
| REFUND_CERTIFICATE | Refund certificate | Your refund certificate for order #{orderNo} is ready. |
| PRODUCT_TAKEN_DOWN | Product removed | #{productTitle} was removed. Reason: #{reason}. Details are in the seller center. |
| REFUND_COMPLETED | Refund complete | Refund of #{amount} for order #{orderNo} is complete. |
| SHIPPING_DELAYED | Shipping delay | Order #{orderNo} is delayed. New estimate: #{eta}. |
| EXCHANGE_SHIPPED | Exchange shipped | Your exchange for order #{orderNo} has shipped. |

Each template also needs a Kakao-approved channel profile (`integrations.solapi.pf_id`).
