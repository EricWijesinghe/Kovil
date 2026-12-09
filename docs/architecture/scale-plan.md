# KOVIL Scale Plan

Status: Proposed (2026-12-09) · Binding decision: ADR-087 in `docs/00-decisions.md` · Owner: founder (solo)
Basis: read of `backend/kovil-app` (1157 main Java files, V1–V93 Flyway) and `infra/terraform` at `main` 5fc0901. Numbers marked **Assumption** are targets to validate with `load/` before the dependent work is called done.

## 1. Target capacity

| Dimension | Phase A (launch+6 mo) | Phase B (target) |
|---|---|---|
| Monthly active users | 100k | 1M |
| Concurrent sessions | 5k | 50k |
| Peak orders | 200/min | 2,000/min (checkout incl. PG calls) |
| Live SKUs / products | 1M | 10M |
| Public read RPS (catalog, detail, categories) | 1.5k | 15k, ≥90% served at edge or Valkey |
| p95 public read (origin) | <150 ms | <100 ms |
| p95 checkout write (origin, excl. PG) | <400 ms | <300 ms |
| RPO / RTO | 5 min / 30 min | 5 min / 15 min |

Assumption: 2,000 orders/min peak = ~33 orders/s; at ~6 lines per order that is ~200 line writes/s and ~10x reads. Sized for 3x headroom.

## 2. Current state: bottlenecks found in code

Evidence is file-level; line numbers are at `5fc0901`.

### 2.1 Database

| # | Finding | Where | Impact |
|---|---|---|---|
| D1 | No read replica or read-only routing. `@Transactional(readOnly = true)` is set in ads, chat, catalog, but the single `DataSource` ignores it. | `backend/kovil-app/src/main/java/com/kovil/ads/SellerAdService.java:44`, `chat/internal/ReplyDeadlineService.java:49`; `infra/terraform/modules/rds-postgres/main.tf` (single instance, `multi_az` var only) | All reads share the writer. |
| D2 | No RDS Proxy. Hikari pool is default per task; app-side pool sizes are not set in `application*.yml`. | `infra/terraform/modules/rds-postgres/`; no `hikari` in `src/main/resources` | Connection storm on ECS scale-out. |
| D3 | Popularity sort uses a correlated `count(*)` per product row over `order_lines JOIN product_variant`. Evaluated for every candidate row of the sort. | `catalog/internal/ProductSearchSql.java:26` (`POPULAR_EXPR`) | O(matched products) subqueries per page. Hot at 10M SKUs. |
| D4 | Trigram matching (`p.title % :q`, `ILIKE '%x%'`) has no trigram GIN index. Only `products_search_fts` (GIN on `search_doc`) exists. | `ProductSearchSql.java` `TEXT_MATCH`; `V9__seller_catalog.sql:118` | Seq scan on `products` for any text query that misses FTS. |
| D5 | Facets run a second full-listing query on the first page. | `catalog/internal/CatalogQueryService.java:111` (`wantFacets`), `ProductFacets` | Doubles DB work for the most common landing query. |
| D6 | Unpartitioned, unbounded growth tables: `orders`, `order_lines`, `ledger_entry` (V14), `event_outbox` (V41), `notify_inbox` (V51), `chat_message` (V1050), `event_publication` (V1). `audit_log` (V45) and `analytics_event` (V35) are already monthly partitioned. | migrations listed | VACUUM/index bloat; retention deletes are row-by-row. |
| D7 | `product_variant` index on `(product_id,size,color)` covers the popularity join. `order_lines_sku` exists (V36). | `V9__seller_catalog.sql:103` | OK. Not a bottleneck. |

Existing indexes that are fine: `orders_user (user_id,id DESC)`, `orders_unpaid` partial, `notify_inbox_user_id_desc`, `notify_inbox_unread` partial, `product_question_feed`, `review_product_feed`, `chat_message_thread_idx (thread_id, seq)`, `event_outbox_due_idx` partial, HNSW on `products.embedding` (V58).

### 2.2 Cache

| # | Finding | Where |
|---|---|---|
| C1 | No public-GET caching on catalog. `GET /v1/categories`, `/v1/products`, `/v1/categories/{slug}/products`, `/v1/products/{id}` set no `Cache-Control` or `ETag`. Only `PublicConfigController` (30 s) and `AdFrameController` (private 300 s) do. | `catalog/api/CatalogController.java:27–77` |
| C2 | `categories()` runs `allCategories` on every call and rebuilds the tree in memory. | `catalog/internal/CatalogQueryService.java:55` |
| C3 | `detail()` runs 4 queries per call (core, seller identity from another module, variants, size chart). | `CatalogQueryService.java:79–86` |
| C4 | Caffeine caches are per-instance and not shared across tasks. Good for FeatureFlags/OpsSettings/RBAC (TTL 30 s). Rate-limit buckets (`Bucket4jRateLimiter`) are per-instance: N tasks gives N× the limit. | `system/FeatureFlagService.java:41`, `shared/ratelimit/Bucket4jRateLimiter.java:24` |
| C5 | Valkey is declared (ADR-006) but only a probe says "disabled in this environment". No cache code uses it. | `system/health/HealthChecks.java:73` |
| C6 | Web purge already exists: `ProductChangedWebPurge` and `WebRevalidator` call Cloudflare/Next revalidation. Good base for event-driven invalidation. | `catalog/internal/ProductChangedWebPurge.java`, `WebRevalidator.java` |

### 2.3 Synchronous external calls in request paths

| # | Call | Where | Risk |
|---|---|---|---|
| E1 | Query embedding for semantic search (AI embedder) runs inline on `/v1/products?q=`. Cache is in-process (`QueryEmbeddingCache`, TTL). | `catalog/internal/SemanticRerank.java:31`, `QueryEmbeddingCache.java:27`, `AiQueryEmbedder.java` | Cold query adds external latency; a slow AI provider stalls search threads. |
| E2 | Turnstile, HIBP breached-password check, OTP send (SOLAPI) in auth request paths. | `auth/internal/CloudflareTurnstileVerifier.java`, `HibpBreachedPasswordChecker.java`, `OtpLoginService.java` | Login latency tied to third parties. HIBP is cached (prefix). |
| E3 | Juso address search has a circuit breaker and cache (`AddressSearchService`) but per-instance. | `address/internal/AddressSearchService.java:26`, `integration/juso/internal/CircuitBreaker.java:12` | Breaker state not shared across tasks. |
| E4 | Payment (Toss) and payout calls run after commit by design (ADR-MRP-1 item 6). Correct, but these share the request thread pool. | `integration/toss/TossPaymentGateway.java` | Needs bulkheads, not a redesign. |
| E5 | Outbox relay is a scheduled worker (`OutboxRelay`, SQS). Good. Module listeners are in-process (Modulith). | `shared/events/OutboxRelay.java` | Side-effects that are not in the outbox (notification fan-out, search index update) run in the request transaction. |

### 2.4 Compute and async

- ECS autoscaling exists on CPU only (`infra/terraform/modules/ecs-service/autoscaling.tf:23`, `ECSServiceAverageCPUUtilization`). No request-count target, no queue-depth target.
- API and workers run in one artifact. `OutboxRelay`, `BestSellerRankJob`, `ReconBreakAlerter` and other `@Scheduled` jobs run on every API task unless a flag gates them. Leader election exists only for Modulith resubmission (`pg_try_advisory_xact_lock`, ADR-A-N1).
- No backpressure: no bounded executor or `503 Retry-After` on overload; Tomcat queue is the only buffer.

## 3. Plan per layer

### 3.1 Database (workstream a)
1. **Read replica + routing.** Phase A: Aurora-compatible move is deferred (ADR-003 threshold); add one RDS read replica (same engine, same region). Add `RoutingDataSource` keyed on `TransactionSynchronizationManager.isCurrentTransactionReadOnly()`, with a read-your-writes guard: a request that wrote in the last 2 s reads from the writer. Reads that feed money, stock or auth always use the writer.
2. **RDS Proxy** in front of writer and reader; pool sizes set via config: Hikari `maximum-pool-size` per task = (proxy max / task count) with a 20% reserve.
3. **Indexes (Flyway V94+, `CREATE INDEX CONCURRENTLY` in a separate non-transactional migration):**
   - `products USING gin (title gin_trgm_ops)` and `(brand gin_trgm_ops)` for `%` and `ILIKE`.
   - Replace `POPULAR_EXPR` with a maintained `product_sales_count (product_id PK, sold_qty)` updated from the order event (same pattern as `product_best_seller`, V103). Popularity sort becomes an index scan on `(status, category_id, sales_count DESC)`.
   - `ledger_entry` and `notify_inbox`: review with `EXPLAIN` on staging before adding; do not add speculative indexes.
4. **Time partitioning** (planned, one table per migration, each with a pre-created default partition and a backfill job, never a big-bang rewrite):
   - Order of work: `event_outbox` and `event_publication` (retention 14 d / 30 d; partition by week), `notify_inbox` (monthly, 180-day retention), `chat_message` (monthly), `ledger_entry` (monthly; it is append-only, so partition by `posted_at` with the existing FK moved to the journal), `order_lines` and `orders` last (partition key `created_at`; requires PK to include `created_at`, so it is a dual-write migration with a cut-over window).
   - Retention deletes become `DROP PARTITION`.
5. **Connection budget.** Writes stay under the proxy; batch jobs (`BestSellerRankJob`, settlement) get a separate pool and run on the worker service only.
6. **Facets.** Compute facets from a materialized view refreshed every 60 s (`CONCURRENTLY`), not per request.

### 3.2 Caching and CDN (workstream b)
1. **Edge caching on public GETs.** `GET /v1/categories` → `Cache-Control: public, max-age=300, stale-while-revalidate=600` plus `ETag`. `GET /v1/products/{id}` → `public, max-age=60, s-maxage=300`. Listing with a `q` or `cursor` → `public, max-age=30`; with `facets` or personal parameters → `no-store`. Cloudflare Cache Rules honour `s-maxage`; the origin never sees a warm key.
2. **Valkey read-through caches** (ElastiCache Valkey, already ADR-006): `categories:{lang}`, `product:detail:{publicId}:{lang}` (5 min), `config:public` (existing ETag). Fill on miss; invalidate by event (`ProductApproved`, `ProductTakenDown`, `ProductPriceChanged` are already domain events) plus TTL as a backstop.
3. **Shared rate limits.** Move `Bucket4jRateLimiter` buckets to Valkey (token bucket via Lua). Keep Caffeine as the L1 fallback when Valkey is down; fail-open only for read endpoints.
4. **Images.** S3 + Cloudflare; add a resize path (`/cdn-cgi/image/width=…,format=auto`) for thumbnails and `srcset`; long-lived immutable URLs keyed by content hash.
5. **Home feed and best-sellers** cached per category for 60 s in Valkey.

### 3.3 Search and feed (workstream c)
1. **Stay on PostgreSQL** for MVP to 10M SKUs: FTS (GIN, exists) + trigram (add) + pgvector HNSW (exists) + `product_sales_count`. Justification: no extra service bill until >100k live SKUs (ADR-005), and the hybrid scoring already lives in SQL.
2. **Threshold to move to OpenSearch** (ADR-005 trigger): any of: p95 search >300 ms at 15k RPS after replica + cache, facet cardinality causing >1 s, or >50 analyzers needed (Korean morphological analysis: `nori` is only available in OpenSearch). Plan the index pipeline now (outbox → `ProductChanged` → indexer) so the switch is a consumer, not a rewrite.
3. **Embedding in the background.** Query embeddings: keep the in-process cache, add a 150 ms hard timeout and fall back to FTS-only. Product embeddings: computed by the worker on approval, never on the request path (`ProductEmbeddingBackfill` already exists as a job).
4. **Feed.** Feed = precomputed per-user list in Valkey (`feed:{userId}`, capped 200 ids), built by a worker from follow/like events. Cold users get category best-sellers.

### 3.4 Compute and async (workstream d)
1. **Two ECS services from one image**: `kovil-api` (HTTP only; `kovil.jobs.enabled=false`) and `kovil-worker` (`kovil.jobs.enabled=true`, `kovil.http.enabled=false`). Same digest, different env; keeps the ADR-020 "scale by config" rule.
2. **Autoscaling policies**: API on `ALBRequestCountPerTarget` (target ~1,000 req/min per task) and CPU 60%; worker on SQS `ApproximateNumberOfMessagesVisible` per queue (step scaling, min 1, max N per env).
3. **Move side-effects to SQS**: notification fan-out, search index updates, analytics writes, web revalidation, Popbill tax invoice, and push. Each consumer is idempotent by `event_id` (table `consumed_event (consumer, event_id)` with unique key). Request path writes outbox row in the same transaction and returns.
4. **Backpressure.** Bounded Tomcat threads and a bounded executor per integration (Toss, SOLAPI, Juso) with `503 Retry-After: 2` on saturation. Circuit breakers shared via Valkey where state must agree across tasks.
5. **Checkout protection.** `Idempotency-Key` already required on money routes (ADR-004). Add a per-user queue token when the peak rate exceeds the configured limit: return `429` with `Retry-After`, never drop.
6. **Load tests.** `load/` gets k6 scenarios that match §1 peaks; the gate for each workstream is its scenario passing at the Phase B target on staging.

## 4. Build tasks

The four tasks are file-disjoint. Shared file touched by more than one: `backend/kovil-app/src/main/resources/db/migration` (new `V94+` only; each task uses its own number range, see brief).

- **(a) `db-scale`**: RDS read replica + `RoutingDataSource` (read-only routing with read-your-writes window); RDS Proxy in `infra/terraform/modules/rds-postgres` (**depends on PR #169 merge**); Hikari pool config; migrations `V9400–V9499`: concurrent trigram GIN indexes, `product_sales_count` table and backfill; partitioning of `event_outbox` and `event_publication` first (`V9450+`). Tests: routing unit test; `EXPLAIN` assertions for popularity and text query on the test DB.
- **(b) `cache-cdn`**: `Cache-Control`/`ETag` on `CatalogController` public GETs and `PublicConfigController`; Valkey read-through caches for `categories` and `product detail` with event-driven eviction from `ProductApproved`/`ProductTakenDown`/`ProductPriceChanged`; Valkey-backed rate limiter with Caffeine fallback; image resize URL helper. Touches `catalog/api`, `catalog/internal` (cache classes only), `shared/ratelimit`. No migrations.
- **(c) `search-feed`**: replace `POPULAR_EXPR` with `product_sales_count` reads (coordinate schema with (a): (a) owns the table migration, (c) owns the query and the consumer that maintains it, so (c) depends on (a)'s V9400 migration); query-embedding timeout and FTS fallback in `SemanticRerank`/`QueryEmbeddingCache`; facet materialized view refresh job; precomputed per-user feed in Valkey; OpenSearch trigger metrics (no OpenSearch resources). Touches `catalog/internal` (search classes), `feed` module if present, no migrations except `V9500–V9599`.
- **(d) `compute-async`**: split `kovil-api` and `kovil-worker` via `kovil.jobs.enabled` / `kovil.http.enabled` flags and their ECS services in `infra/terraform/modules/ecs-service` and `infra/terraform/envs/*` (**depends on PR #169 merge**); request-count and SQS-depth autoscaling; `consumed_event` idempotency table (migration `V9600`); move notification fan-out and web revalidation to SQS consumers; bounded executors and `503 Retry-After` for integrations; k6 scenarios in `load/`. Touches `shared/events`, `notify/internal`, `system/ops`, `infra/terraform`.

Dependency order: (d) infra part and (a) infra part need #169 merged first. Code parts of all four can merge in any order because each feature flag defaults off (`kovil.scale.*`).

## 5. Out of scope tonight

- Aurora migration (ADR-003 trigger: failover <30 s or >1 replica needed at scale).
- OpenSearch resources (ADR-005 trigger not met).
- Partitioning `orders` and `order_lines` (planned, requires cut-over window; not safe without staging rehearsal).
- Multi-region.

## 6. Open risks

- Assumption: Valkey in ap-northeast-2 availability (ADR-006 note: unverified).
- Assumption: Cloudflare Pro plan supports `s-maxage` cache rules at the volume above.
- Read-your-writes window of 2 s is a heuristic; checkout and payment always read the writer.
- Partitioning `ledger_entry` touches money code: needs reconciliation test before merge.
