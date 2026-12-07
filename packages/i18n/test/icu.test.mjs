import { test } from "node:test";
import assert from "node:assert/strict";
import { formatIcu } from "../src/icu.mjs";

const items = "{count, plural, one {# item} other {# items}}";

test("plural picks the category for the locale", () => {
  assert.equal(formatIcu("en", items, { count: 1 }), "1 item");
  assert.equal(formatIcu("en", items, { count: 3 }), "3 items");
});

test("select picks the matching branch and falls back to other", () => {
  const msg = "{gender, select, female {her order} other {their order}}";
  assert.equal(formatIcu("en", msg, { gender: "female" }), "her order");
  assert.equal(formatIcu("en", msg, { gender: "unknown" }), "their order");
});

test("plain {arg} placeholders still substitute", () => {
  assert.equal(formatIcu("ko", "안녕 {name}", { name: "민" }), "안녕 민");
});
