import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

const tokens = JSON.parse(readFileSync(join(dirname(fileURLToPath(import.meta.url)), "..", "tokens.json"), "utf8"));

test("ADR-030 rev.6: primary action is black with a white label; pay is pink", () => {
  assert.equal(tokens.color.action.bg.$value, "#111111");
  assert.equal(tokens.color.action.onBg.$value, "#FFFFFF");
  assert.equal(tokens.color.savings.bg.$value, "#D0185E");
  assert.equal(tokens.color.brand.bg.$value, "#FF3E8A");
});

test("ADR-030 rev.6: white page, Kovil Pink accent, black ink, no blue", () => {
  assert.equal(tokens.color.light.bg.$value, "#FFFFFF");
  assert.equal(tokens.color.aurora.start.$value, "#FFFFFF");
  assert.equal(tokens.color.text.$value, "#111111");
  assert.equal(tokens.color.light.trust.bg.$value, "#111111");
});

test("ADR-030 rev.6: pink is the selection/NEW/pay accent with a 10% wash and large-text-only text", () => {
  assert.equal(tokens.color.brand.wash.$value, "#FFF0F5");
  assert.equal(tokens.color.brand.textLarge.$value, "#E5226F");
  assert.equal(tokens.color.brand.text.$value, "#C8145E");
});

test("ADR-030 rev.6: pink tint is the selection/NEW fill, never a text fill", () => {
  assert.equal(tokens.color.saffron.$value, "#FFC9DD");
  assert.equal(tokens.color.sparkle.bg.$value, "#FFC9DD");
  assert.equal(tokens.color.sparkle.onBg.$value, "{color.ink}");
  assert.notEqual(tokens.surface.dark.cta.$value, "{color.saffron}");
});

test("ADR-030 rev.6: radii are small and type is dense", () => {
  assert.equal(tokens.radius.sm.$value, 6);
  assert.equal(tokens.radius.lg.$value, 10);
  assert.equal(tokens.font.body.$value, 14);
  assert.equal(tokens.font.price.$value, 24);
});
