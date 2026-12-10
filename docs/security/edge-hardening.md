# Edge and app security hardening

Scope: Cloudflare zone `kovilstyle.com` (apps/web, app., console., api.) and the Spring API.
Applied by `.github/workflows/edge-harden.yml` (manual, idempotent) running `scripts/edge/cloudflare-harden.sh`.
ZAP passive baseline: `.github/workflows/zap-edge.yml` (manual, per host, artifacts attached to the run).

## Cloudflare controls

| Control | Setting | Notes |
|---|---|---|
| TLS mode | SSL Full (strict) | ALB HTTPS listener has an ACM cert (`alb.tf`). |
| HTTPS | Always Use HTTPS, automatic HTTPS rewrites | |
| TLS version | min TLS 1.2, TLS 1.3 on | |
| HSTS | max-age 1y, includeSubDomains, preload, nosniff | Preload submission is a manual step at hstspreload.org, only after the domain is confirmed HTTPS-clean on every subdomain. |
| Bot | Bot Fight Mode on | Plan-gated; script reports SKIPPED if not available. |
| WAF | Cloudflare Managed Ruleset, latest | Deployed in managed phase at default action. OWASP Core needs Pro+ and is not enabled. |
| Rate limits | `auth` 60/min/IP, `payments` 30/min/IP, `orders` 60/min/IP on api host, block 600s | Per-IP. Korean carriers use CGNAT, so limits are generous; app-level limits (`AuthRateLimits`) remain the per-user control. Free plan allows one rule. |
| Security headers | CSP, X-Content-Type-Options, X-Frame-Options DENY, Referrer-Policy strict-origin-when-cross-origin, Permissions-Policy | Set by a response-header transform on all five public hosts. |

CSP is enforced, not report-only. It allows `'unsafe-inline'` for script and style because the built apps are not yet nonce/hash-based. This is a known weakening; tighten when the build emits hashes.

## API (Spring)

- CORS: exact-origin allowlist `kovil.cors.allowed-origins` (default: kovilstyle.com, www., app., console., seller.). No wildcard, no credentials. Covered by `CorsAllowlistTest`.
- Auth is bearer JWT, CSRF disabled, session STATELESS, no auth cookies set. Cookie flags (`Secure`, `HttpOnly`, `SameSite`) therefore have no surface today; re-check if a cookie flow is added.
- Actuator: only `health` (with probes) is exposed. `env`, `metrics` and the rest are not exposed and not anonymous (`PublicRoutesTest`).
- Rate limiting in app: auth, OTP, refresh, step-up, and others via `RateLimiter`. Payments and orders have no app-level limiter; the edge rules above are the current control.

## Live status (2026-12-08, run 48093511148)

| Item | State |
|---|---|
| ssl strict, always HTTPS, min TLS 1.2, TLS 1.3, auto HTTPS rewrites, browser check, HSTS (1y, includeSubDomains, preload) | LIVE. Verified: HSTS on kovilstyle.com, app., console. Root redirects to HTTPS. |
| Bot Fight Mode, rate-limit rules, managed WAF, security-header transform | NOT APPLIED. The `CLOUDFLARE_API_TOKEN` repo secret returns `Authentication error` on bot_management, rulesets phase PUT. It has zone settings scope only. Needed: a token with Zone WAF Edit, Zone Rulesets Edit (or Firewall Services Edit), Bot Management Edit, scoped to kovilstyle.com. Re-run `edge-harden` after updating the secret. |
| api.kovilstyle.com | No DNS record yet. Record is created by terraform edge module (PR #169 prod stack). Edge checks for api. are blocked until it exists. |

## ZAP passive baseline (run 48095473091, 2026-12-08)

| Host | FAIL | WARN | Result |
|---|---|---|---|
| kovilstyle.com | 0 | 9 | Pass. Warnings below. |
| console.kovilstyle.com | 0 | 11 | Pass. Warnings below. |
| app.kovilstyle.com | pending at time of writing | | |
| api.kovilstyle.com | n/a | n/a | Scan failed: host does not resolve (DNS not created). |

Warnings and disposition:

- CSP script-src unsafe-inline (10055): accepted for now. Next build emits inline scripts. Remove when hashes or nonces land.
- Permissions-Policy not set (10063): fixed by the header transform above, once the token has scope.
- Cross-Origin-Embedder-Policy missing (90004): accepted. COEP breaks third-party embeds (Toss, Cloudflare Turnstile).
- Sec-Fetch-Dest missing (90005): informational, not a server defect.
- Re-examine cache-control (10015), Non-storable content (10049): informational, expected for dynamic pages.
- Base64 disclosure (10094): informational, bundle strings.
- Private IP disclosure (2): false positive. Match is inside `_next/static/chunks/app/%5Blocale%5D/layout-*.js`, a bundle string, not a server address.
- Modern web application (10109): informational.

No FAIL-level finding on any scanned host.

## Open items

- Owner: update `CLOUDFLARE_API_TOKEN` scopes (see table) and re-run `edge-harden`.
- Verify api. after terraform creates the record: rerun `zap-edge` for api.kovilstyle.com.
- Tighten CSP (nonces/hashes) before enabling COEP.
- Preload-list submission at hstspreload.org is a manual owner action.
