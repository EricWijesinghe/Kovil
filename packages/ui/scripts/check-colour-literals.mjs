// Colour-literal guard: apps must read semantic colour tokens, never paste their hex values.
// Scope: prices, savings, urgency, trust roles plus the black CTA (action), sunny sparkle and deal saffron fills (ADR-030 rev.4).
import { readFileSync, readdirSync, statSync } from "node:fs";
import { dirname, join, relative } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, "..", "..", "..");
const GUARDED_ROLES = ["savings", "urgency", "trust", "action", "sparkle"];
const SCAN_ROOTS = ["apps/customer/app", "apps/customer/src", "packages/ui/src"];
const NEUTRALS = new Set(["#FFFFFF", "#FFF", "#000000", "#000"]);
const SKIP = /\.(test|spec)\.[tj]sx?$|\/mock\//;

/** Pure: hex literals (upper-cased) that belong to the guarded token roles, from DTCG source. */
export function guardedHexes(tokens) {
  const hexes = new Set([tokens.color.saffron.$value]);
  for (const role of GUARDED_ROLES) {
    for (const node of Object.values(tokens.color[role] ?? {})) {
      if (node && typeof node === "object" && typeof node.$value === "string" && node.$value.startsWith("#")) hexes.add(node.$value);
    }
  }
  // Pure white/black are neutrals (surfaces, ink) even when a role reuses them as "on" colours.
  return [...hexes].map((h) => h.toUpperCase()).filter((h) => !NEUTRALS.has(h));
}

/** Pure: lines of `file` containing a guarded hex literal. */
export function findLiterals(source, hexes) {
  return source.split("\n").flatMap((line, i) => {
    const upper = line.toUpperCase();
    return hexes.some((h) => upper.includes(h)) ? [`${i + 1}: ${line.trim()}`] : [];
  });
}

function* walk(dir) {
  for (const name of readdirSync(dir)) {
    const p = join(dir, name);
    if (statSync(p).isDirectory()) yield* walk(p);
    else if (/\.[tj]sx?$/.test(name)) yield p;
  }
}

const isMain = process.argv[1] && fileURLToPath(import.meta.url) === process.argv[1];
if (isMain) {
  const hexes = guardedHexes(JSON.parse(readFileSync(join(root, "packages/ui/tokens.json"), "utf8")));
  const problems = SCAN_ROOTS.flatMap((r) => [...walk(join(root, r))])
    .map((file) => [relative(root, file).replaceAll("\\", "/"), file])
    .filter(([rel]) => !SKIP.test(rel))
    .flatMap(([rel, file]) => findLiterals(readFileSync(file, "utf8"), hexes).map((l) => `${rel}:${l}`));
  for (const p of problems) console.error(p);
  if (problems.length > 0) process.exit(1);
  console.log("colour literals ok");
}
