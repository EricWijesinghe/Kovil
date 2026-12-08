import { test } from "node:test";
import assert from "node:assert/strict";
import { Linter } from "eslint";
import logicalStyles from "../eslint-logical-styles.mjs";

const linter = new Linter({ configType: "flat" });
const config = [{ languageOptions: { parserOptions: { ecmaFeatures: { jsx: true } } } }, ...logicalStyles];
const flagged = (code) => linter.verify(code, config, { filename: "view.tsx" }).map((m) => m.ruleId);

test("physical margin/padding/border keys are flagged in style objects", () => {
  assert.equal(flagged("const s = { marginLeft: 4 };").length, 1);
  assert.equal(flagged("const s = { paddingRight: 4, borderLeftWidth: 1 };").length, 2);
});

test("logical style keys pass", () => {
  assert.deepEqual(flagged("const s = { marginStart: 4, paddingEnd: 4, borderStartWidth: 1, start: 0 };"), []);
});

test("edge left/right are flagged only inside style context", () => {
  assert.equal(flagged("const a = <View style={{ left: 0 }} />;").length, 1);
  assert.deepEqual(flagged("const pos = { left: 0, right: 0 };"), []);
});

test("kebab-case CSS text with physical sides is flagged, logical CSS passes", () => {
  assert.equal(flagged('const css = "margin-left: 4px";').length, 1);
  assert.equal(flagged("const css = `text-align: right;`;").length, 1);
  assert.deepEqual(flagged('const css = "margin-inline-start: 4px; text-align: start";'), []);
});
