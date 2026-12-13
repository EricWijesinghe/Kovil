// Logo lock: pins sha256 of brand assets (app icon, adaptive icon, favicon, splash, web icons, logo vectors).
// Pins are the DEFAULT assets generated from the company logo board (브랜드/로고_시안.html, logo C) by scripts/brand-assets.
// Any change fails CI (`ci` -> `logo-lock` job). Text files are hashed after CRLF->LF so Windows checkouts match CI.
// Runtime branding (developer console logo/app name override) is config served at runtime and is not affected.
// Updating the pins is an owner decision: run with --print, review the diff, commit it with the owner's approval.
import { createHash } from "node:crypto";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { resolve, dirname } from "node:path";

const TEXT_EXT = /\.(svg|ts|tsx|json)$/;

export function digestOf(path, bytes) {
  const data = TEXT_EXT.test(path) ? Buffer.from(bytes.toString("utf8").replace(/\r\n/g, "\n"), "utf8") : bytes;
  return createHash("sha256").update(data).digest("hex");
}

export function compareLocks(pinned, actual) {
  const problems = [];
  for (const [path, want] of Object.entries(pinned)) {
    const got = actual[path];
    if (got === undefined) problems.push(`missing: ${path}`);
    else if (got !== want) problems.push(`changed: ${path} (pinned ${want}, now ${got})`);
  }
  for (const path of Object.keys(actual)) {
    if (!(path in pinned)) problems.push(`unpinned new asset: ${path}`);
  }
  return problems;
}

function hashAll(root, paths) {
  const out = {};
  for (const p of paths) {
    try {
      out[p] = digestOf(p, readFileSync(resolve(root, p)));
    } catch {
      // missing file: left out, reported as "missing" by compareLocks
    }
  }
  return out;
}

function main() {
  const here = dirname(fileURLToPath(import.meta.url));
  const root = resolve(here, "../..");
  const manifest = JSON.parse(readFileSync(resolve(here, "manifest.json"), "utf8"));
  const actual = hashAll(root, Object.keys(manifest.files));
  if (process.argv.includes("--print")) {
    process.stdout.write(`${JSON.stringify({ files: actual }, null, 2)}\n`);
    return 0;
  }
  const problems = compareLocks(manifest.files, actual);
  if (problems.length > 0) {
    for (const p of problems) console.error(`logo-lock: ${p}`);
    console.error("logo-lock: brand assets must not change. If the owner approved a change, update manifest.json with --print.");
    return 1;
  }
  console.log(`logo-lock: ${Object.keys(manifest.files).length} assets match`);
  return 0;
}

if (process.argv[1] && fileURLToPath(import.meta.url) === resolve(process.argv[1])) {
  process.exitCode = main();
}
