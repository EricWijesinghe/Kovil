import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

// Design rule: Kovil Pink #FF3E8A is for points only (discount, coupon, selection, pay). Decorative use is a violation.
const tokens = JSON.parse(readFileSync(join(dirname(fileURLToPath(import.meta.url)), "..", "tokens.json"), "utf8"));
const PINK = "#FF3E8A";
// Roles that may carry the pink: selection/pay fills, the deal CTA gradient end, and the filled wishlist heart.
const ALLOWED = ["color.brand.bg", "color.light.brand.bg", "color.saffronDeep", "color.rose"];

/** Pure: dotted paths of every DTCG leaf whose $value equals `hex` (case-insensitive). */
function leavesWith(node, hex, path = []) {
  if (node && typeof node === "object" && "$value" in node) {
    return String(node.$value).toUpperCase() === hex ? [path.join(".")] : [];
  }
  if (!node || typeof node !== "object") return [];
  return Object.entries(node).flatMap(([k, v]) => leavesWith(v, hex, [...path, k]));
}

test("pink #FF3E8A appears only in allowed point roles", () => {
  assert.deepEqual(leavesWith(tokens, PINK).sort(), [...ALLOWED].sort());
});
