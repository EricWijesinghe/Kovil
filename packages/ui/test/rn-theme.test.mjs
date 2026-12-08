import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";
import { themeDts, themeFrom } from "../scripts/rn-theme.mjs";

// Flatten tokens.json the way Style Dictionary exposes allTokens (path + value); surface refs are not needed for the theme.
const tokensJson = JSON.parse(readFileSync(join(dirname(fileURLToPath(import.meta.url)), "..", "tokens.json"), "utf8"));
function flatten(node, path = []) {
  if ("$value" in node) return [{ path, value: node.$value }];
  return Object.entries(node).flatMap(([k, v]) => flatten(v, [...path, k]));
}
const dictionary = { allTokens: flatten(tokensJson).filter((t) => t.path[0] !== "surface") };

test("rev.6: RN theme drops the web-only aurora and blob tokens", () => {
  const { color } = themeFrom(dictionary);
  assert.equal("aurora" in color, false);
  assert.equal("blobs" in color, false);
  assert.equal(color.brand.bg, "#FF3E8A");
  assert.equal(color.brand.textLarge, "#E5226F");
});

test("elevation is exported as numbers for shadows", () => {
  const { elevation } = themeFrom(dictionary);
  assert.deepEqual(elevation.card, { offsetY: 2, radius: 8, opacity: 0.06 });
});

test("gradient tuples keep the shape Kovil components expect", () => {
  const { gradient } = themeFrom(dictionary);
  assert.equal(gradient.cta.length, 2);
  assert.equal(gradient.tiles.length, 5);
  assert.deepEqual(gradient.tiles[1], ["#D9D9D9", "#EEEEEE"]);
});

test("declarations type tuples with exact length", () => {
  assert.match(themeDts(dictionary), /readonly cta: readonly \[string, string\]; readonly sheen: readonly \[string, string, string\]/);
});
