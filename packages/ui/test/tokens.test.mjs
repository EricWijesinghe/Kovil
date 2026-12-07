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
  assert.equal(tokens.color.text.$value, "#1B2B44");
});

test("rev.4 primary action is vivid blue with a white label, not saffron (HireVisa-inspired)", () => {
  assert.equal(tokens.color.action.bg.$value, "#2563EB");
  assert.equal(tokens.color.action.onBg.$value, "#FFFFFF");
  assert.notEqual(tokens.color.action.bg.$value, "{color.saffron}");
});

test("rev.4 deals accent is saffron with ink label; sparkle highlights use the sunny yellow", () => {
  assert.equal(tokens.color.saffron.$value, "#F5A524");
  assert.equal(tokens.color.sparkle.bg.$value, "#FFC93C");
  assert.equal(tokens.color.sparkle.onBg.$value, "{color.ink}");
});
