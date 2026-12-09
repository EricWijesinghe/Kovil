import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";
import { themeDts, themeFrom } from "../scripts/rn-theme.mjs";

// Flatten tokens.json the way Style Dictionary exposes allTokens (path + value).
const tokensJson = JSON.parse(readFileSync(join(dirname(fileURLToPath(import.meta.url)), "..", "tokens.json"), "utf8"));
function flatten(node, path = []) {
  if ("$value" in node) return [{ path, value: node.$value }];
  return Object.entries(node).flatMap(([k, v]) => flatten(v, [...path, k]));
}
const dictionary = { allTokens: flatten(tokensJson) };

test("P3: RN theme exports colour, radius, space and font only", () => {
  const theme = themeFrom(dictionary);
  assert.deepEqual(Object.keys(theme).sort(), ["color", "font", "radius", "space"]);
  assert.equal(theme.color.brand.bg, "#FF3E8A");
  assert.equal(theme.color.brand.textLarge, "#E5226F");
});

test("declarations type the theme with the same shape as the JS", () => {
  assert.match(themeDts(dictionary), /export declare const radius: \{/);
  assert.doesNotMatch(themeDts(dictionary), /gradient|elevation|blur/);
});
