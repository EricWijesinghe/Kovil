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

test("rev.6 black action and pink tint roles are guarded; neutrals are not", () => {
  const t = { color: { saffron: { $value: "#FFC9DD" }, action: { bg: { $value: "#111111" }, onBg: { $value: "#FFFFFF" } }, savings: {}, urgency: {}, trust: {}, sparkle: { bg: { $value: "#FFC9DD" } } } };
  assert.deepEqual(guardedHexes(t).sort(), ["#111111", "#FFC9DD"]);
});

test("neutral white/black are never guarded even when a role reuses them", () => {
  const tokens = { color: { saffron: { $value: "#FFB547" }, savings: { on: { $value: "#FFFFFF" } }, urgency: { ink: { $value: "#000000" } }, trust: {} } };
  assert.deepEqual(guardedHexes(tokens), ["#FFB547"]);
});
