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

- CORS: exact-origin allowlist `kovil.cors.allowed-origins` (default: kovilstyle.com, www., app., console.). No wildcard, no credentials. Covered by `CorsAllowlistTest`.
- Auth is bearer JWT, CSRF disabled, session STATELESS, no auth cookies set. Cookie flags (`Secure`, `HttpOnly`, `SameSite`) therefore have no surface today; re-check if a cookie flow is added.
- Actuator: only `health` (with probes) is exposed. `env`, `metrics` and the rest are not exposed and not anonymous (`PublicRoutesTest`).
- Rate limiting in app: auth, OTP, refresh, step-up, and others via `RateLimiter`. Payments and orders have no app-level limiter; the edge rules above are the current control.

## Open items

- Verify live results of each step against the run log (plan-gated items may be SKIPPED).
- ZAP findings: see the zap-edge run artifacts; each accepted or fixed finding is recorded below.
