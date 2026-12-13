import { test } from "node:test";
import assert from "node:assert/strict";
import {
  checkRepo,
  findMissingKeys,
  flattenKeys,
  referencedLocaleFiles,
  templatePattern,
  unpairedKo,
} from "../scripts/check-used-keys.mjs";

const en = new Set(["languageFirst.title", "cn.loading", "lang.title", "notify.kind.orders.title", "st.PAID"]);

test("static key missing from en is reported with its file", () => {
  const sources = { "apps/customer/src/A.tsx": 'x = t("pdp.details")' };
  assert.deepEqual(findMissingKeys(sources, en), ["apps/customer/src/A.tsx: missing en key pdp.details"]);
});

test("present static keys and matching template keys pass", () => {
  const sources = { "a.tsx": "t('languageFirst.title'); t(`st.${s}`); t(\"cn.loading\"); t(`notify.kind.${g.id}.title`)" };
  assert.deepEqual(findMissingKeys(sources, en), []);
});

test("a template key with no matching en key is reported", () => {
  const sources = { "a.tsx": "t(`notify.kind.${g.id}.explain`)" };
  assert.deepEqual(findMissingKeys(sources, en), ["a.tsx: no en key matches template notify.kind.${g.id}.explain"]);
});

test("both branches of a ternary key are checked", () => {
  const sources = { "a.tsx": 't(done ? "lang.title" : "pdp.missing")' };
  assert.deepEqual(findMissingKeys(sources, en), ["a.tsx: missing en key pdp.missing"]);
});

test("a fully dynamic template has nothing to check", () => {
  assert.equal(templatePattern("${key}"), null);
  assert.ok(templatePattern("a.${x}.b").test("a.anything.b"));
});

test("nested locale objects flatten to dotted keys", () => {
  assert.deepEqual([...flattenKeys({ a: { b: "x" }, "c.d": "y" })].sort(), ["a.b", "c.d"]);
});

test("only imported locale files count, and an en fragment needs its ko pair", () => {
  const text = [
    'import en from "@kovil/i18n/locales/en.json";',
    'import a from "@kovil/i18n/locales/pending/a.en.json";',
    '() => import("@kovil/i18n/locales/pending/b.en.json")',
    '() => import("@kovil/i18n/locales/pending/b.ko.json")',
  ].join("\n");
  const refs = referencedLocaleFiles(text);
  assert.deepEqual([...refs.en].sort(), ["en", "pending/a", "pending/b"]);
  assert.deepEqual(unpairedKo(refs), ["apps/customer: pending/a.en.json is imported but pending/a.ko.json is not"]);
});

test("real apps have no key missing from the dictionaries they load", () => {
  assert.deepEqual(checkRepo(), []);
});
