import { test } from "node:test";
import assert from "node:assert/strict";
import { readdirSync, readFileSync, statSync } from "node:fs";
import { join, relative, resolve } from "node:path";
import { fileURLToPath } from "node:url";

// ADR-079: no emoji glyphs in customer UI or the design system. Icons come from packages/ui line icons.
const here = fileURLToPath(new URL(".", import.meta.url));
const repo = resolve(here, "../../..");
const roots = [resolve(here, "../src"), join(repo, "apps/customer/app"), join(repo, "apps/customer/src")];
// Pictographs, dingbats and regional indicators; the variation selector U+FE0F is not matched on its own.
const EMOJI = /\p{Extended_Pictographic}|[\u{1F1E6}-\u{1F1FF}]/u;

function sourceFiles(dir) {
  return readdirSync(dir).flatMap((name) => {
    const path = join(dir, name);
    if (statSync(path).isDirectory()) return name === "node_modules" || name === "dist" ? [] : sourceFiles(path);
    return /\.(tsx?|jsx?)$/.test(name) && !/\.test\./.test(name) ? [path] : [];
  });
}

test("no emoji glyph in customer UI or packages/ui source", () => {
  const offenders = roots
    .flatMap((root) => sourceFiles(root))
    .flatMap((file) =>
      readFileSync(file, "utf8")
        .split("\n")
        .map((line, i) => (EMOJI.test(line) ? `${relative(repo, file)}:${i + 1}` : null))
        .filter(Boolean),
    );
  assert.deepEqual(offenders, []);
});

test("emoji matcher catches pictographs and flags, ignores plain text and symbols used as glyphs", () => {
  assert.ok(EMOJI.test("🛒 cart"));
  assert.ok(EMOJI.test("flag 🇰🇷"));
  assert.ok(!EMOJI.test("₩30,000 › All ‹ back"));
});
