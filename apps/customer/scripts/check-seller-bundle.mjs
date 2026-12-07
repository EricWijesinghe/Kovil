// Run after `expo export --platform web --output-dir dist`. Fails if the eager chunks carry seller code.
import { existsSync, readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";
import { findLeaks, initialScripts, missingMarkers } from "./seller-bundle.mjs";

const app = join(dirname(fileURLToPath(import.meta.url)), "..");
const dist = join(app, "dist");
const problems = missingMarkers(readFileSync(join(app, "src/api/sellerMoney.ts"), "utf8"));

const scripts = existsSync(join(dist, "index.html")) ? initialScripts(readFileSync(join(dist, "index.html"), "utf8")) : [];
if (scripts.length === 0) problems.push("dist/index.html has no initial <script src>; run build first");
const chunks = scripts.map((src) => [src, readFileSync(join(dist, src.replace(/^\//, "")), "utf8")]);
problems.push(...findLeaks(chunks));

for (const p of problems) console.error(p);
if (problems.length > 0) process.exit(1);
console.log(`seller bundle gate ok (${chunks.length} initial chunk(s))`);
