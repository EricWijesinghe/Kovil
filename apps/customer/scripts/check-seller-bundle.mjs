// Run after `expo export --platform web --output-dir dist` (static output: one HTML per route).
// Customer pages must not load seller screen code. A page loads only its <script> tags eagerly; Metro
// chunks that are not script tags are fetched only through import() when a seller route is opened, so
// the static graph checked here is the script tags of every non-seller page (home, product, ...).
import { existsSync, readFileSync, readdirSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join, relative, sep } from "node:path";
import { collectMarkers, findLeaks, initialScripts, markerProblems } from "./seller-bundle.mjs";

const app = join(dirname(fileURLToPath(import.meta.url)), "..");
const dist = join(app, "dist");
const SOURCE = /\.(ts|tsx)$/;
const SELLER_SEGMENTS = new Set(["money", "orders", "products", "returns", "reviews", "onboarding", "seller"]);
const isSellerPath = (rel) => rel.startsWith(join("app", "(seller)")) || rel.startsWith(join("src", "seller"));

const readSources = (dirs) =>
  dirs.flatMap((dir) =>
    existsSync(join(app, dir))
      ? readdirSync(join(app, dir), { recursive: true })
          .filter((f) => SOURCE.test(f))
          .map((f) => [relative(app, join(app, dir, f)), readFileSync(join(app, dir, f), "utf8")])
      : [],
  );

const sources = readSources(["app", "src"]);
const markers = collectMarkers(
  sources.filter(([rel]) => isSellerPath(rel)).map(([, src]) => src),
  sources.filter(([rel]) => !isSellerPath(rel)).map(([, src]) => src),
);
const problems = markerProblems(markers);

const pages = existsSync(dist)
  ? readdirSync(dist, { recursive: true })
      .filter((f) => f.endsWith(".html"))
      .map((f) => relative(dist, join(dist, f)))
      .filter((rel) => !SELLER_SEGMENTS.has(rel.split(sep)[0]))
  : [];
if (!pages.includes("index.html")) problems.push("dist/index.html missing; run build first");

for (const page of pages) {
  const scripts = initialScripts(readFileSync(join(dist, page), "utf8"));
  const chunks = scripts.map((src) => [src, readFileSync(join(dist, src.replace(/^\//, "")), "utf8")]);
  problems.push(...findLeaks(chunks, markers).map((p) => `${page}: ${p}`));
}

for (const p of problems) console.error(p);
if (problems.length > 0) process.exit(1);
console.log(`seller bundle gate ok (${markers.length} markers, ${pages.length} non-seller page(s))`);
