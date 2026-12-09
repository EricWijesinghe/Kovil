import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

const tokens = JSON.parse(readFileSync(join(dirname(fileURLToPath(import.meta.url)), "..", "tokens.json"), "utf8"));

test("guide v1.3 2.1: primary action is black with a white label", () => {
  assert.equal(tokens.color.action.bg.$value, "#111111");
  assert.equal(tokens.color.action.onBg.$value, "#FFFFFF");
  assert.equal(tokens.color.savings.bg.$value, "#D0185E");
  assert.equal(tokens.color.brand.bg.$value, "#FF3E8A");
});

test("P3: white content page, black ink, no legacy palette names", () => {
  assert.equal(tokens.color.light.bg.$value, "#FFFFFF");
  assert.equal(tokens.color.text.$value, "#111111");
  assert.equal(tokens.color.light.trust.bg.$value, "#111111");
  for (const legacy of ["aurora", "blob", "saffron", "saffronDeep", "teal", "rose", "glass", "glassStrong", "glassBorder", "solidGlass", "sky", "sparkle", "night", "gradient", "elevation", "blur"]) {
    assert.equal(legacy in tokens, false, `${legacy} is a removed group or token`);
    assert.equal(legacy in tokens.color, false, `color.${legacy} is removed`);
  }
});

test("P3: pink is the selection, coupon, discount, pay and NEW accent with a wash and large-text-only text", () => {
  assert.equal(tokens.color.brand.wash.$value, "#FFF0F5");
  assert.equal(tokens.color.brand.textLarge.$value, "#E5226F");
  assert.equal(tokens.color.brand.text.$value, "#C8145E");
});

test("P3: radii follow the guide (photos 0-2, banner 6, buttons 10-12, pill for chips only)", () => {
  assert.equal(tokens.radius.xs.$value, 2);
  assert.equal(tokens.radius.md.$value, 6);
  assert.equal(tokens.radius.lg.$value, 10);
  assert.equal(tokens.radius.xl.$value, 12);
  assert.equal(tokens.radius.pill.$value, 999);
});

test("P3: inner-screen titles are 17 (centred); body 14; price 24", () => {
  assert.equal(tokens.font.title.$value, 17);
  assert.equal(tokens.font.body.$value, 14);
  assert.equal(tokens.font.price.$value, 24);
});
