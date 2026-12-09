// Run after `expo export --platform web --output-dir dist` (static output).
import { existsSync, readFileSync, statSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";
import { budgetProblems, initialScripts, sellerLeaks, sumSizes } from "./web-bundle-budget.mjs";

// Budget for the JS the home route loads eagerly (dist/index.html scripts). Measured 2026-12-08:
// __common ~1.4MB + entry ~1.1MB + metro runtime (sizes as Expo prints them, rounded to 0.1MB), rounded up,
// plus 10%. The seller UI ships in the shared chunk by design (ADR-012 rev): raise the budget only with
// a perf reason, and move seller code behind a split (tracked in the perf issue) to lower it.
// 2026-12-08: +react-native-svg +react-native-gesture-handler for glass icons / LiquidTabBar (owner-requested
// interaction quality); reduce via #170 seller split + icon tree-shaking.
// 2026-12-09: +1 KB for seller shell group labels and wired seller pending keys in the eager i18n dictionary (+704 B, PR #500).
// 2026-12-09: +~4 KB over main for C-29 cart option change sheet, sold-out option strike, C-30 share toast, C-31 claim summary sent to the seller chat (shared modules hoisted into common). Trim before the next raise.
// 2026-12-09: +~8.5 KB for buyer chat list/room (C-32..C-34: translated bubbles, photo attach, escalation banner), claim photo upload (C-33), shared media upload client, and c32 i18n keys (en+ko eager). CI-measured 3211555 on PR #616; main was already 3203550. Trim (eager i18n dictionaries are the largest share) before the next raise.
// 2026-12-09: +~1.7 KB over the CI-measured 3201327 (margin for next slice) for guest-cart sign-in merge (C-05) and KR mobile address validation (C-37, PR #586).
// 2026-12-09: +~11.5 KB over main (local build main 3218058, branch 3229613) for seller product registration review: standard colour link and per-size stock, s-reg-4 image translation and s-reg-5 translation preview, and the registration copy (en+ko eager) that was never wired. Trim (lazy-load the seller registration dictionaries) before the next raise.
// 2026-12-09: +~2 KB for product registration S-11/S-12/S-13 (cosmetics step, display attributes, rejection screen). Registration copy and its code load with the lazy seller route; the only eager cost is the addMessages hook and the ApiError detail field. Trim with the seller split (#170).
// 2026-12-09: +~12 KB for C-70..C-72 (address edit/default/delete, notice topics, currency sheet; en+ko keys eager). CI-measured on this branch: 3231408 over main 3219000. Trim the eager i18n dictionaries (load the c70-72 keys with the route) before the next raise.
const BUDGET_BYTES = 3_232_000;

const app = join(dirname(fileURLToPath(import.meta.url)), "..");
const dist = join(app, "dist");
const indexHtml = join(dist, "index.html");
if (!existsSync(indexHtml)) {
  console.error("dist/index.html missing; run build first");
  process.exit(1);
}
const entries = initialScripts(readFileSync(indexHtml, "utf8")).map((src) => ({
  src,
  bytes: statSync(join(dist, src.replace(/^\//, ""))).size,
}));
const { total, files } = sumSizes(entries);
for (const f of files) console.log(`${String(f.bytes).padStart(10)}  ${f.src}`);
console.log(`${String(total).padStart(10)}  total (budget ${BUDGET_BYTES})`);
const problems = budgetProblems(total, BUDGET_BYTES);
for (const p of problems) console.error(p);
// Seller UI must not be in any eager chunk (ADR-012 rev 2, #170).
const leaks = sellerLeaks(entries.map((e) => ({ src: e.src, text: readFileSync(join(dist, e.src.replace(/^\//, "")), "utf8") })));
for (const l of leaks) console.error(l);
if (problems.length + leaks.length > 0) process.exit(1);
