# Wiring: seller-identity (#56, #57, #58)

Not wired by this slice. Merge agent or owning slices must do the following.

- Config (blocker when SQS is on): `SellerEventWiring` registers the `seller` consumer group. `EventExternalizer` fails startup unless `kovil.events.sqs.queues.seller` is set. Add `seller: ${SELLER_EVENTS_QUEUE_URL}` under `queues` in `application-prod.yml`, `application-stg.yml`, `application-uat.yml`, and a localhost default in `application-dev.yml`. Infra must create the queue first.
- Handler: `SellerRequestSubmitted` handler is a no-op (shortcut in `SellerEventWiring`). Replace it when the admin review queue exists.
- Migrations: none. Offset +2 unused.
- Console (owner: console slice): review queue screen backed by `GET /v1/admin/seller/applications` and approve/reject POSTs. The fan-out above is the input for notifications, not a UI dependency.
- Customer (owner: customer slice): seller application status screen reads `GET /v1/seller/application`. No new endpoints in this slice.
- Identity read path: `SellerApi.identityOf(userId)` returns masked business number and decrypted contact/address for product pages. Keep it server-side only.
- Category path: `CatalogQueryRepository.categoryPath(categoryId, lang)` returns root-to-leaf names with ko/en/slug fallback. Not exposed by an endpoint yet; catalog controller owner decides whether breadcrumbs need it.
