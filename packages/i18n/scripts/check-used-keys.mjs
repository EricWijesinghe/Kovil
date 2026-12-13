// CI gate (P0-1): every t('key') used by apps/customer or apps/console must resolve in the English dictionary that
// app actually loads, so no screen can show a raw key. The customer app only loads the locale files its sources import
// (src/i18n/index.tsx eagerly or deferred, seller screens through addMessages); a pending fragment that exists but is
// never imported still renders raw keys, so customer keys are checked against exactly those files. Template keys (t(`notify.kind.${id}.title`)) must match at least one real key.
import { existsSync, readFileSync, readdirSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join, relative } from "node:path";

const here = dirname(fileURLToPath(import.meta.url));
const ROOT = join(here, "..", "..", "..");
const LOCALES = join(ROOT, "packages", "i18n", "locales");
const CUSTOMER_DIRS = ["apps/customer/app", "apps/customer/src"];
const CONSOLE_DIRS = ["apps/console/src"];
const KEY = "[A-Za-z][\\w.-]*";
const STATIC = new RegExp(`\\bt\\(\\s*(["'])(${KEY})\\1`, "g");
const TERNARY = new RegExp(`\\bt\\(\\s*[\\w.!?&|\\s]+\\?\\s*(["'])(${KEY})\\1\\s*:\\s*(["'])(${KEY})\\3`, "g");
const TEMPLATE = /\bt\(\s*`([^`]*\$\{[^`]*)`/g;
const LOCALE_REF = /@kovil\/i18n\/locales\/((?:pending\/)?[\w.-]+)\.(en|ko)\.json|@kovil\/i18n\/locales\/(en|ko)\.json/g;

/** Flattens nested locale objects to dotted keys (en.json mixes flat and nested namespaces). */
export const flattenKeys = (node, prefix = "", out = new Set()) => {
  for (const [key, value] of Object.entries(node)) {
    if (value && typeof value === "object" && !Array.isArray(value)) flattenKeys(value, `${prefix}${key}.`, out);
    else out.add(`${prefix}${key}`);
  }
  return out;
};

const escapeRe = (s) => s.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");

/** Pure: a template key body (`a.${x}.b`) as an anchored regex, or null when it has no static text to check. */
export function templatePattern(body) {
  const parts = body.split(/\$\{[^}]*\}/);
  if (parts.join("").replace(/[.\s]/g, "") === "") return null;
  return new RegExp(`^${parts.map(escapeRe).join(".+")}$`);
}

/** Pure: keys used in sources (relPath -> text) that the English key set lacks, as "file: key" lines. */
export function findMissingKeys(sources, enKeys) {
  const problems = [];
  const all = [...enKeys];
  for (const [file, text] of Object.entries(sources)) {
    const used = [...text.matchAll(STATIC)].map((m) => m[2]);
    for (const m of text.matchAll(TERNARY)) used.push(m[2], m[4]);
    for (const key of used) if (!enKeys.has(key)) problems.push(`${file}: missing en key ${key}`);
    for (const m of text.matchAll(TEMPLATE)) {
      const re = templatePattern(m[1]);
      if (re && !all.some((k) => re.test(k))) problems.push(`${file}: no en key matches template ${m[1]}`);
    }
  }
  return [...new Set(problems)];
}

/** Pure: locale files referenced by the customer i18n index, split by language (names relative to locales/). */
export function referencedLocaleFiles(indexText) {
  const out = { en: new Set(), ko: new Set() };
  for (const m of indexText.matchAll(LOCALE_REF)) {
    if (m[3]) out[m[3]].add(m[3]);
    else out[m[2]].add(m[1]);
  }
  return out;
}

/** Pure: pending fragments the customer loads in English but not in Korean (Korean would show English or raw text). */
export function unpairedKo(refs) {
  return [...refs.en].filter((name) => name !== "en" && !refs.ko.has(name)).map((n) => `apps/customer: ${n}.en.json is imported but ${n}.ko.json is not`);
}

const readKeys = (file) => flattenKeys(JSON.parse(readFileSync(file, "utf8")));

/** English keys the customer app actually loads: the en files its sources import. */
export function customerEnKeys(root = ROOT) {
  const refs = referencedLocaleFiles(Object.values(scanDirs(CUSTOMER_DIRS, root)).join("\n"));
  const locales = join(root, "packages", "i18n", "locales");
  const files = [...refs.en].map((n) => (n === "en" ? join(locales, "en.json") : join(locales, `${n}.en.json`)));
  return new Set(files.flatMap((f) => [...readKeys(f)]));
}

/** English keys the console loads: en.json, every en pending batch (import.meta.glob) and the console overlay. */
export function loadEnKeys(localesDir = LOCALES) {
  const files = [join(localesDir, "en.json"), join(localesDir, "..", "console", "en.json")];
  const pending = join(localesDir, "pending");
  for (const f of readdirSync(pending)) if (f.endsWith(".en.json")) files.push(join(pending, f));
  return new Set(files.flatMap((f) => [...readKeys(f)]));
}

const isSource = (name, withTests) => /\.(tsx?|jsx?)$/.test(name) && (withTests || !/\.test\./.test(name));

function collectSources(root, dir, out = {}, withTests = false) {
  for (const entry of readdirSync(dir, { withFileTypes: true })) {
    const path = join(dir, entry.name);
    if (entry.name === "node_modules" || entry.name === "__tests__") continue;
    if (entry.isDirectory()) collectSources(root, path, out, withTests);
    else if (isSource(entry.name, withTests)) out[relative(root, path).replaceAll("\\", "/")] = readFileSync(path, "utf8");
  }
  return out;
}

export function scanDirs(dirs, root = ROOT, withTests = false) {
  const sources = {};
  for (const dir of dirs) if (existsSync(join(root, dir))) collectSources(root, join(root, dir), sources, withTests);
  return sources;
}

/** Every problem in the repo: customer keys vs customer-loaded files, console keys vs console files, ko pairing. */
export function checkRepo(root = ROOT) {
  const refs = referencedLocaleFiles(Object.values(scanDirs(CUSTOMER_DIRS, root)).join("\n"));
  return [
    ...findMissingKeys(scanDirs(CUSTOMER_DIRS, root), customerEnKeys(root)),
    ...findMissingKeys(scanDirs(CONSOLE_DIRS, root), loadEnKeys(join(root, "packages", "i18n", "locales"))),
    ...unpairedKo(refs),
  ];
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const problems = checkRepo();
  if (problems.length > 0) {
    process.stderr.write(`${problems.join("\n")}\n`);
    process.exit(1);
  }
  process.stdout.write("i18n used-key check passed\n");
}
