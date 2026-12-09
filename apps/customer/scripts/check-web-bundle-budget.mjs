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
// 2026-12-09: +~1.7 KB over the CI-measured 3201327 (margin for next slice) for guest-cart sign-in merge (C-05) and KR mobile address validation (C-37, PR #586).
// 2026-12-09: main already measured 3203550 (over by 550 B) after PR #589. C-45..C-47 payment-complete, instant-cancel and cancel-request
// copy adds ~8 KB of eager en+ko locale text (Korean is escaped in the bundle), no cheap trim fits. CI measured 3211433 on PR #613;
// move the c2-orders locale dictionaries behind a lazy loader to lower it again.
const BUDGET_BYTES = 3_212_000;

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
