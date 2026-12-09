import { test } from "node:test";
import assert from "node:assert/strict";
import { findLiterals, guardedHexes } from "../scripts/check-colour-literals.mjs";

const tokens = { color: { warning: { bg: { $value: "#FEF0C7" } }, savings: { text: { $value: "#5CE6A8" } }, urgency: {}, trust: {} } };

test("guarded hexes cover the warning fill and the savings role, case-insensitive", () => {
  assert.deepEqual(guardedHexes(tokens).sort(), ["#5CE6A8", "#FEF0C7"]);
  assert.deepEqual(findLiterals('tone="#5ce6a8"', guardedHexes(tokens)), ['1: tone="#5ce6a8"']);
});

test("unrelated hexes and token references pass", () => {
  assert.deepEqual(findLiterals('tone={color.savings.text} c="#FFFFFF"', guardedHexes(tokens)), []);
});

test("black action and warning roles are guarded; neutrals are not", () => {
  const t = { color: { warning: { bg: { $value: "#FEF0C7" } }, action: { bg: { $value: "#111111" }, onBg: { $value: "#FFFFFF" } }, savings: {}, urgency: {}, trust: {} } };
  assert.deepEqual(guardedHexes(t).sort(), ["#111111", "#FEF0C7"]);
});

test("neutral white/black are never guarded even when a role reuses them", () => {
  const tokens = { color: { warning: { bg: { $value: "#FEF0C7" } }, savings: { on: { $value: "#FFFFFF" } }, urgency: { ink: { $value: "#000000" } }, trust: {} } };
  assert.deepEqual(guardedHexes(tokens), ["#FEF0C7"]);
});
