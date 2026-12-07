# Wiring: media slice (V62)

Module `com.kovil.media`. Public API: `com.kovil.media.api` (`MediaApi`, `MediaPurpose`, `MediaView`, `MediaDtos`, `MediaController`). Everything else is `internal`.

## Endpoints (owner-scoped, RFC 9457 errors)
- `POST /v1/media/uploads` body `{purpose, contentType, contentLength}` returns 201 `{id, uploadUrl, method, headers, expiresAt}`. Client PUTs the bytes to `uploadUrl` with the returned `Content-Type`.
- `POST /v1/media/uploads/{id}/complete` returns 202 after the staged object is verified.
- `GET /v1/media/{id}` returns status, moderation status and `urls`.
- Permissions: `media:upload`, `media:read` (seeded in V62 for CUSTOMER, SELLER, STAFF, ADMIN). PRODUCT and SELLER_DOC also need a seller-side role (SELLER, STAFF, ADMIN, DEVELOPER).

## Public API for other modules
- `MediaApi.requireReadyOwned(ownerId, purpose, ids)`: throws unless every id is owned by `ownerId`, READY, APPROVED and has `purpose`. Call it inside the caller's write path before saving any link.
- `MediaApi.publicViews(ids)`: CDN URLs for approved PRODUCT and REVIEW media. Private purposes never appear.

## Callers that must change (owned by other slices; not edited here)
| Caller | Today | Change |
|---|---|---|
| review (V19 `review_media.storage_key`, `ReviewRequest.mediaKeys`, `ReviewValidator` prefix check) | client sends S3 keys under `reviews/{userId}/` | accept `mediaIds` (max 5); call `requireReadyOwned(userId, REVIEW, ids)`; store media id. Drop key-prefix validation |
| returns (V16 `return_photo.s3_key`, prefix `returns/`) | client sends S3 keys | accept media ids; `requireReadyOwned(buyerId, RETURN, ids)`; store media id. Seller reads via signed GET (`GET /v1/media/{id}` is owner-only, so seller access needs a returns-side read path that calls `MediaApi` or a new staff/seller endpoint; not built here) |
| catalog (`product_images`) | URL or key per image | accept media ids from seller; `requireReadyOwned(sellerId, PRODUCT, ids)`; render via `publicViews` |
| seller documents (F09-01, manual docs) | no upload path yet | upload with purpose SELLER_DOC; store media id; review via a staff endpoint (not built) |
| support (`support/` attachment keys) | keys under `support/{userId}/` | accept media ids with purpose SUPPORT. Private, so the reader needs a signed GET path |

## Storage and CDN
- Config: `kovil.media.provider` is `s3` or `none` (default). `none` fails closed: uploads return 503. Prod must set `s3`. Local dev uses MinIO with `kovil.media.endpoint`, `bucket`, `region`, and `publicBaseUrl` (for example the Cloudflare `media.` host).
- Key layout: `quarantine/{purpose}/{id}` (staged original, never public, deleted after processing); `{purpose}{id}/{thumbnail|medium|large}.webp` (variants). Public variants are served through the CDN for `product/` and `review/` only. Bucket and CDN origin policy must not expose `quarantine/`, `return/`, `seller-doc/`, or `support/`.
- Lifecycle: expire `quarantine/` objects after 7 days. Expire rows still PENDING_UPLOAD after 1 day (cleanup job not built).
- IAM: presign needs `s3:PutObject` on `quarantine/*` and `s3:GetObject` on variant prefixes. The worker needs `s3:GetObject` on `quarantine/*`, `s3:PutObject` on variant prefixes, and `s3:DeleteObject` on `quarantine/*`.

## Pipeline
- Accepted types: JPEG, PNG, WebP. Format is checked from magic bytes, and the declared type must match. Limits: 10 MB images, 20 MB seller docs. Pixel cap: 25 MP.
- Worker: `MediaProcessingJob` runs every 15 s on every node. It claims up to 10 rows with SKIP LOCKED. Malware scan runs first. Re-encode goes through a fresh ARGB canvas, which strips EXIF and GPS. Output is WebP at 320, 960 and 1600 px max edge, no upscaling. Private purposes keep only `large`.
- Moderation: scan CLEAN gives moderation APPROVED. Infected or unsupported content gives REJECTED with a reason. Other failures give FAILED.

## Known gaps (shortcut)
- AVIF not produced. There is no pure-Java AVIF encoder. Upgrade when a maintained one exists.
- EXIF orientation is not applied before the strip, so rotated phone photos stay rotated. Upgrade with an EXIF parser.
- WebP output is lossless (plugin default). Lossy quality is a size optimisation for later.
- Malware scan is a Noop placeholder. Bind a real `MalwareScanner` (for example ClamAV) through the environment.
- Rows stuck in PROCESSING after a crash are not reset. Add a sweeper.
- `ArchitectureTest.MODULES` does not list `media` yet. Add it in the merge step.
