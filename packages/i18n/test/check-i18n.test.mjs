import { test } from "node:test";
import assert from "node:assert/strict";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { findProblems, loadLocales } from "../scripts/check-i18n.mjs";

const here = dirname(fileURLToPath(import.meta.url));
const en = { c: { hi: "Hi {name}", n: "{count} left" } };
const ok = { en, ko: { c: { hi: "안녕 {name}", n: "{count}개" } } };

test("complete locales pass", () => {
  assert.deepEqual(findProblems(ok), []);
});

test("missing key is reported", () => {
  const bad = { ...ok, ko: { c: { hi: "안녕 {name}" } } };
  assert.deepEqual(findProblems(bad), ["ko: missing key c.n"]);
});

test("optional non-customer key may fall back to en", () => {
  const withSeller = { en: { ...en, s: { t: "Seller" } }, ko: { ...en, s: { t: "판매자" } }, ar: { c: en.c } };
  assert.deepEqual(findProblems(withSeller), []);
});

test("unknown key is reported", () => {
  const bad = { ...ok, ko: { c: { hi: "안녕 {name}", n: "{count}", x: "x" } } };
  assert.deepEqual(findProblems(bad), ["ko: unknown key c.x"]);
});

test("placeholder drift is reported", () => {
  const bad = { ...ok, ko: { c: { hi: "안녕 {user}", n: "{count}" } } };
  assert.deepEqual(findProblems(bad), ["ko: placeholders differ in c.hi"]);
});

test("missing canonical locale is reported", () => {
  assert.deepEqual(findProblems({ en }), ["ko: canonical locale missing"]);
});

test("shipped locales (21) pass the gate", () => {
  const locales = loadLocales(join(here, "..", "locales"));
  assert.equal(Object.keys(locales).length, 21);
  assert.deepEqual(findProblems(locales), []);
});
