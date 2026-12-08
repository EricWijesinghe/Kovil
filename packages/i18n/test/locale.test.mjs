import { test } from "node:test";
import assert from "node:assert/strict";
import { LOCALES, LOCALE_STORAGE_KEY, isRtl, readStoredLocale, resolveDefaultLocale, storeLocale } from "../src/locale.mjs";

const memory = (initial = {}) => {
  const data = new Map(Object.entries(initial));
  return { getItem: (k) => data.get(k) ?? null, setItem: (k, v) => data.set(k, v) };
};

test("default locale is en when nothing is stored", () => {
  assert.equal(resolveDefaultLocale(undefined), "en");
  assert.equal(resolveDefaultLocale(null), "en");
  assert.equal(resolveDefaultLocale(""), "en");
  assert.equal(resolveDefaultLocale("xx"), "en");
});

test("explicit stored choice wins, by exact tag or base language", () => {
  assert.equal(resolveDefaultLocale("ko"), "ko");
  assert.equal(resolveDefaultLocale("ko-KR"), "ko");
  assert.equal(resolveDefaultLocale("zh-Hans"), "zh-Hans");
  assert.equal(resolveDefaultLocale(" JA "), "ja");
});

test("the 21 locales are all selectable", () => {
  assert.equal(LOCALES.length, 21);
  for (const code of LOCALES) assert.equal(resolveDefaultLocale(code), code);
});

test("Arabic and Urdu are RTL, others are LTR", () => {
  assert.equal(isRtl("ar"), true);
  assert.equal(isRtl("ur"), true);
  assert.equal(isRtl("ar-EG"), true);
  assert.equal(isRtl("en"), false);
  assert.equal(isRtl("ko"), false);
});

test("stored choice is read and written under the shared key", () => {
  const store = memory({ [LOCALE_STORAGE_KEY]: "ko" });
  assert.equal(readStoredLocale(store), "ko");
  storeLocale("vi", store);
  assert.equal(store.getItem(LOCALE_STORAGE_KEY), "vi");
});

test("missing or failing storage means no explicit choice", () => {
  assert.equal(readStoredLocale(undefined), null);
  const broken = { getItem: () => { throw new Error("denied"); } };
  assert.equal(readStoredLocale(broken), null);
});
