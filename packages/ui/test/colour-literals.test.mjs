import { test } from "node:test";
import assert from "node:assert/strict";
import { findLiterals, guardedHexes } from "../scripts/check-colour-literals.mjs";

const tokens = { color: { saffron: { $value: "#FFB547" }, savings: { text: { $value: "#5CE6A8" } }, urgency: {}, trust: {} } };

test("guarded hexes cover saffron and the savings role, case-insensitive", () => {
  assert.deepEqual(guardedHexes(tokens).sort(), ["#5CE6A8", "#FFB547"]);
  assert.deepEqual(findLiterals('tone="#5ce6a8"', guardedHexes(tokens)), ['1: tone="#5ce6a8"']);
});

test("unrelated hexes and token references pass", () => {
  assert.deepEqual(findLiterals('tone={color.savings.text} c="#FFFFFF"', guardedHexes(tokens)), []);
});

test("rev.4 action blue and sparkle roles are guarded", () => {
  const t = { color: { saffron: { $value: "#F5A524" }, action: { bg: { $value: "#2563EB" }, onBg: { $value: "#FFFFFF" } }, savings: {}, urgency: {}, trust: {}, sparkle: { bg: { $value: "#FFC93C" } } } };
  assert.deepEqual(guardedHexes(t).sort(), ["#2563EB", "#F5A524", "#FFC93C"]);
});

test("neutral white/black are never guarded even when a role reuses them", () => {
  const tokens = { color: { saffron: { $value: "#FFB547" }, savings: { on: { $value: "#FFFFFF" } }, urgency: { ink: { $value: "#000000" } }, trust: {} } };
  assert.deepEqual(guardedHexes(tokens), ["#FFB547"]);
});
