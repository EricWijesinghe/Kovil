// Run after `expo export --platform web --output-dir dist`. Fails if an eager chunk carries seller screen literals.
import { existsSync, readFileSync, readdirSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join, relative } from "node:path";
import { collectMarkers, findLeaks, initialScripts, markerProblems } from "./seller-bundle.mjs";

const app = join(dirname(fileURLToPath(import.meta.url)), "..");
const dist = join(app, "dist");
const SOURCE = /\.(ts|tsx)$/;
const isSellerPath = (rel) => rel.startsWith(join("app", "(seller)")) || rel.startsWith(join("src", "seller"));

const readAll = (dirs) =>
  dirs.flatMap((dir) =>
    existsSync(join(app, dir))
      ? readdirSync(join(app, dir), { recursive: true })
          .filter((f) => SOURCE.test(f))
          .map((f) => [relative(app, join(app, dir, f)), readFileSync(join(app, dir, f), "utf8")])
      : [],
  );

const sources = readAll(["app", "src"]);
const sellerSources = sources.filter(([rel]) => isSellerPath(rel)).map(([, src]) => src);
const sharedSources = sources.filter(([rel]) => !isSellerPath(rel)).map(([, src]) => src);
const markers = collectMarkers(sellerSources, sharedSources);
const problems = markerProblems(markers);

const scripts = existsSync(join(dist, "index.html")) ? initialScripts(readFileSync(join(dist, "index.html"), "utf8")) : [];
if (scripts.length === 0) problems.push("dist/index.html has no initial <script src>; run build first");
const chunks = scripts.map((src) => [src, readFileSync(join(dist, src.replace(/^\//, "")), "utf8")]);
problems.push(...findLeaks(chunks, markers));

for (const p of problems) console.error(p);
if (problems.length > 0) process.exit(1);
console.log(`seller bundle gate ok (${markers.length} seller markers, ${chunks.length} initial chunk(s))`);
