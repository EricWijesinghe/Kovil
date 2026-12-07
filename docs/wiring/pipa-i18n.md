# Wiring: pipa-i18n (wave 13)

i18n merge (merge agent):
- `packages/i18n/locales/pending/pipa-i18n.zh-Hans.json` and `pipa-i18n.vi.json`: 293 flat dotted keys, one per en key added since wave 9 (parent of 9a6e84d). Deep-merge into `zh-Hans.json` / `vi.json`. Placeholders verified against en. Keys are literal dotted (no nested objects) because `inbox.bell` and `telecom.arc` are both strings and parents.
- No `pipa-i18n.{en,ko}.json`: every new key already exists in en.json and ko.json (0 missing).
- PIPA/privacy keys: the 36 `privacy.*` keys used by `apps/customer/app/(shop)/settings/privacy.tsx` and `src/privacy/*` are NOT in en/ko. They are supplied by `pending/privacy-ui.{en,ko,zh-Hans,vi}.json` (see `docs/wiring/privacy-ui.md`). No separate pipa en/ko file, to avoid duplicate keys. Email bodies are Java-side (`EmailTemplateKey`), not i18n JSON.

Coverage: `node packages/i18n/scripts/check-i18n.mjs` prints `info: <locale> coverage X%` for zh-Hans and vi (informational; does not fail). Pre-merge: 4.8% (67/1384).

Env note: `packages/i18n/test/icu.test.mjs` fails locally with ERR_MODULE_NOT_FOUND `intl-messageformat` (no npm install in this worktree). Not caused by this slice.
