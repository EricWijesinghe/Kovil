// Compares a locale file against en.json: same flattened key set, same ICU placeholder names per key.
// Usage: node scripts/compare-locale.mjs <path-to-locale.json> [...more paths]. Exit 1 on any problem.
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { join, dirname } from "node:path";

const here = dirname(fileURLToPath(import.meta.url));
const EN_PATH = join(here, "..", "locales", "en.json");

const flatten = (obj, prefix = "") =>
  Object.entries(obj).flatMap(([k, v]) =>
    typeof v === "object" && v !== null ? flatten(v, `${prefix}${k}.`) : [[`${prefix}${k}`, String(v)]],
  );
const placeholders = (s) => [...s.matchAll(/\{(\w+)\}/g)].map((m) => m[1]).sort().join(",");

export function compareLocale(enData, localeData) {
  const en = new Map(flatten(enData));
  const loc = new Map(flatten(localeData));
  const problems = [];
  for (const key of en.keys()) if (!loc.has(key)) problems.push(`missing key ${key}`);
  for (const [key, value] of loc) {
    if (!en.has(key)) problems.push(`unknown key ${key}`);
    else if (placeholders(value) !== placeholders(en.get(key))) problems.push(`placeholders differ in ${key}`);
  }
  return problems;
}

const isMain = process.argv[1] && fileURLToPath(import.meta.url) === process.argv[1];
if (isMain) {
  const enData = JSON.parse(readFileSync(EN_PATH, "utf8"));
  let failed = false;
  for (const path of process.argv.slice(2)) {
    const problems = compareLocale(enData, JSON.parse(readFileSync(path, "utf8")));
    console.log(`${path}: ${problems.length === 0 ? "OK" : `${problems.length} problem(s)`}`);
    for (const p of problems.slice(0, 50)) console.log(`  ${p}`);
    if (problems.length) failed = true;
  }
  process.exit(failed ? 1 : 0);
}
