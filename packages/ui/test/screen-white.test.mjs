import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

// Owner rule: white background on every screen. Screen must not offer a grey surface option.
const src = readFileSync(new URL("../src/Screen.tsx", import.meta.url), "utf8");

test("Screen paints the white light background only", () => {
  assert.match(src, /backgroundColor: color\.light\.bg/);
  assert.doesNotMatch(src, /calm/);
});
