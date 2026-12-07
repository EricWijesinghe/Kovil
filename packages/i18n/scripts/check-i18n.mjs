// Locale gate (ADR-029): en and ko are complete; other locales must carry the customer (c.) and kiosk (k.) keys,
// the rest falls back to en at runtime. Fails (exit 1) on missing required keys, unknown keys or {arg} drift.
import { readdirSync, readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { join, dirname } from "node:path";

const CANONICAL = ["en", "ko"];
const REQUIRED_PREFIXES = ["c.", "k."];
const flatten = (obj, prefix = "") =>
  Object.entries(obj).flatMap(([k, v]) =>
    typeof v === "object" && v !== null ? flatten(v, `${prefix}${k}.`) : [[`${prefix}${k}`, String(v)]],
  );
const args = (s) => [...s.matchAll(/\{(\w+)\}/g)].map((m) => m[1]).sort().join(",");

/** Pure: returns a list of human-readable problems; empty means the locales pass. */
export function findProblems(locales) {
  const problems = [];
  const en = new Map(flatten(locales.en ?? {}));
  for (const code of CANONICAL) if (!locales[code]) problems.push(`${code}: canonical locale missing`);
  for (const [code, data] of Object.entries(locales)) {
    if (code === "en") continue;
    const map = new Map(flatten(data));
    const required = (key) => CANONICAL.includes(code) || REQUIRED_PREFIXES.some((p) => key.startsWith(p));
    for (const key of en.keys()) if (required(key) && !map.has(key)) problems.push(`${code}: missing key ${key}`);
    for (const [key, value] of map) {
      if (!en.has(key)) problems.push(`${code}: unknown key ${key}`);
      else if (args(value) !== args(en.get(key))) problems.push(`${code}: placeholders differ in ${key}`);
    }
  }
  return problems;
}

export const REPORTED_LOCALES = ["ar", "bn", "hi", "id", "ja", "kk", "km", "ky", "mn", "my", "ne", "ru", "si", "th", "tl", "ur", "uz", "vi", "zh-Hans"];

/** Pure, informational: percent of en keys each reported locale carries (never fails the gate). */
export function coverage(locales, codes = REPORTED_LOCALES) {
  const enKeys = flatten(locales.en ?? {}).map(([k]) => k);
  const total = enKeys.length;
  return codes.map((code) => {
    const have = new Set(flatten(locales[code] ?? {}).map(([k]) => k));
    const hit = enKeys.filter((k) => have.has(k)).length;
    return { code, hit, total, pct: total === 0 ? 0 : Math.round((hit / total) * 1000) / 10 };
  });
}

/** Reads every *.json in dir, keyed by locale code (file name without extension). */
export function loadLocales(dir) {
  return Object.fromEntries(
    readdirSync(dir)
      .filter((f) => f.endsWith(".json"))
      .map((f) => [f.slice(0, -5), JSON.parse(readFileSync(join(dir, f), "utf8"))]),
  );
}

const isMain = process.argv[1] && fileURLToPath(import.meta.url) === process.argv[1];
if (isMain) {
  const dir = join(dirname(fileURLToPath(import.meta.url)), "..", "locales");
  const locales = loadLocales(dir);
  const problems = findProblems(locales);
  for (const c of coverage(locales)) console.log(`info: ${c.code} coverage ${c.pct}% (${c.hit}/${c.total} keys)`);
  for (const p of problems) console.error(p);
  if (problems.length > 0) process.exit(1);
  console.log("i18n ok");
}
