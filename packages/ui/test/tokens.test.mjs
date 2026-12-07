import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

const tokens = JSON.parse(readFileSync(join(dirname(fileURLToPath(import.meta.url)), "..", "tokens.json"), "utf8"));

test("saffron is a fill only, never text (ADR-030 rev.3)", () => {
  assert.equal(tokens.surface.dark.cta.$value, "{color.saffron}");
  for (const node of [tokens.color.action.text, tokens.color.light.action.text]) {
    assert.notEqual(node.$value, "{color.saffron}");
    assert.notEqual(node.$value, "#FFB547");
  }
});

test("light is the default: white page, near-white aurora end", () => {
  assert.equal(tokens.color.light.bg.$value, "#FFFFFF");
  assert.equal(tokens.color.aurora.start.$value, "#FFFFFF");
  assert.equal(tokens.color.text.$value, "#1D1D1F");
});
