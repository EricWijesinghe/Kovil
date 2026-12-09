import { test } from "node:test";
import assert from "node:assert/strict";
import { findMissingKeys, flattenKeys, loadEnKeys, scanRepo } from "../scripts/check-used-keys.mjs";

const en = new Set(["languageFirst.title", "cn.loading", "lang.title"]);

test("static key missing from en is reported with its file", () => {
  const sources = { "apps/customer/src/A.tsx": 'x = t("pdp.details")' };
  assert.deepEqual(findMissingKeys(sources, en), ["apps/customer/src/A.tsx: missing en key pdp.details"]);
});

test("present keys and dynamic template keys pass", () => {
  const sources = { "a.tsx": "t('languageFirst.title'); t(`st.${s}`); t(\"cn.loading\")" };
  assert.deepEqual(findMissingKeys(sources, en), []);
});

test("nested locale objects flatten to dotted keys", () => {
  assert.deepEqual([...flattenKeys({ a: { b: "x" }, "c.d": "y" })].sort(), ["a.b", "c.d"]);
});

test("real apps have no static key missing from en", () => {
  assert.deepEqual(findMissingKeys(scanRepo(), loadEnKeys()), []);
});
