# Wiring: ads-sandbox (F13-03, issue #118)

Scope: sandboxed creative serving on the ads-usercontent origin (ADR-035).

## Done in code
- Serving: `backend/kovil-app/.../ads/api/AdFrameController.java` serves `GET /v1/ads/frames/{serveId}` only when the request host equals the host of `kovil.ads.usercontent-origin`; otherwise 404 (fail closed). Response CSP from `CreativeFramePolicy.csp(webOrigin, mediaOrigin)`.
- Web: `apps/web/config/security.ts` frame-src allowlist = ads-usercontent origin only.
- postMessage allowlist: empty. Creatives run without `allow-scripts`, so they cannot post messages. `apps/web/components/CampaignFrame.tsx` has no bridge. `apps/web/components/CampaignFrame.test.tsx` asserts the exact sandbox token set and that no window `message` listener is registered.
- Tests: `CreativeFramePolicyTest` (host match, fail-closed, CSP), `apps/web/config/security.test.ts`, `e2e/tests/sandbox/sandbox-escape.spec.ts`.

## Open (owner / infra, not code)
- Separate registrable domain for ads-usercontent (eTLD+1, no cookies on it). Needs purchase and DNS.
- Cloudflare zone and route: `ads-usercontent.<domain>/v1/ads/frames/*` to the API. Terraform not touched here.
- Env: `KOVIL_ADS_USERCONTENT_ORIGIN`, `KOVIL_ADS_WEB_ORIGIN`, `KOVIL_ADS_MEDIA_ORIGIN` (see `docs/DEPLOY-notes.md`).
- Real-origin check: run `ADS_SANDBOX_CREATIVE_URL=https://ads-usercontent.<domain>/creative/<id> pnpm --filter @kovil/e2e e2e:sandbox` once deployed.
- Console `PreviewFrame` still uses `srcDoc` with empty sandbox (no preview-token frame route). Separate follow-up.

## Verification status
- Web vitest for `CampaignFrame.test.tsx` written, not run: worktree has no `node_modules` and `pnpm` is not on PATH.
- Backend: no new Java code in this slice.
