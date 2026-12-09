// CI gate (P0-1): every static t('key') used by apps/customer or apps/console must exist in the English dictionary,
// so no screen can show a raw key. Dynamic keys (t(`st.${s}`)) are not checked: keep their values in en.json.
import { existsSync, readFileSync, readdirSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join, relative } from "node:path";

const here = dirname(fileURLToPath(import.meta.url));
const ROOT = join(here, "..", "..", "..");
const LOCALES = join(ROOT, "packages", "i18n", "locales");
const SCAN_DIRS = ["apps/customer/app", "apps/customer/src", "apps/console/src"];
const USED = /\bt\(\s*(["'`])([A-Za-z][\w.-]*)\1/g;

/** Flattens nested locale objects to dotted keys (en.json mixes flat and nested namespaces). */
export const flattenKeys = (node, prefix = "", out = new Set()) => {
  for (const [key, value] of Object.entries(node)) {
    if (value && typeof value === "object" && !Array.isArray(value)) flattenKeys(value, `${prefix}${key}.`, out);
    else out.add(`${prefix}${key}`);
  }
  return out;
};

/** Pure: keys used in sources (relPath -> text) that the English dictionary lacks, as "file: key" lines. */
export function findMissingKeys(sources, enKeys) {
  const problems = [];
  for (const [file, text] of Object.entries(sources)) {
    for (const match of text.matchAll(USED)) {
      if (!enKeys.has(match[2])) problems.push(`${file}: missing en key ${match[2]}`);
    }
  }
  return [...new Set(problems)];
}

/** Every English key the apps load: en.json, the en pending batches and the console overlay (both apps merge these). */
export function loadEnKeys(localesDir = LOCALES) {
  const files = [join(localesDir, "en.json"), join(localesDir, "..", "console", "en.json")];
  const pending = join(localesDir, "pending");
  for (const f of readdirSync(pending)) if (f.endsWith(".en.json")) files.push(join(pending, f));
  return new Set(files.flatMap((f) => [...flattenKeys(JSON.parse(readFileSync(f, "utf8")))]));
}

const isSource = (name) => /\.(tsx?|jsx?)$/.test(name) && !/\.test\./.test(name);

function collectSources(dir, out = {}) {
  for (const entry of readdirSync(dir, { withFileTypes: true })) {
    const path = join(dir, entry.name);
    if (entry.name === "node_modules" || entry.name === "__tests__") continue;
    if (entry.isDirectory()) collectSources(path, out);
    else if (isSource(entry.name)) out[relative(ROOT, path).replaceAll("\\", "/")] = readFileSync(path, "utf8");
  }
  return out;
}

export function scanRepo(root = ROOT) {
  const sources = {};
  for (const dir of SCAN_DIRS) if (existsSync(join(root, dir))) collectSources(join(root, dir), sources);
  return sources;
}

if (process.argv[1] === fileURLToPath(import.meta.url)) {
  const problems = findMissingKeys(scanRepo(), loadEnKeys());
  if (problems.length > 0) {
    process.stderr.write(`${problems.join("\n")}\n`);
    process.exit(1);
  }
  process.stdout.write("i18n used-key check passed\n");
}
