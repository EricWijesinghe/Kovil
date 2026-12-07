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

test("aurora and blobs are rebuilt as ADR-030 ordered arrays", () => {
  const { color } = themeFrom(dictionary);
  assert.deepEqual(color.aurora, ["#FFFFFF", "#FBFBFD", "#F5F5F7", "#F5F5F7"]);
  assert.deepEqual(color.blobs, ["#7C5CFF", "#0FB5AE", "#FF7A59", "#FF4FA3"]);
});

test("elevation is exported as numbers for shadows", () => {
  const { elevation } = themeFrom(dictionary);
  assert.deepEqual(elevation.card, { offsetY: 8, radius: 24, opacity: 0.08 });
});

test("gradient tuples keep the shape Kovil components expect", () => {
  const { gradient } = themeFrom(dictionary);
  assert.equal(gradient.cta.length, 2);
  assert.equal(gradient.tiles.length, 5);
  assert.deepEqual(gradient.tiles[1], ["#19D3C5", "#0B6C8A"]);
});

test("declarations type tuples with exact length", () => {
  assert.match(themeDts(dictionary), /readonly cta: readonly \[string, string\]; readonly sheen: readonly \[string, string, string\]/);
});
