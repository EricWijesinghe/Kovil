import { test } from "node:test";
import assert from "node:assert/strict";
import { findDrift } from "../scripts/check-tokens.mjs";

const generated = "--color-ink: #07061A;\n--color-teal: #19D3C5;";

test("matching values, case-insensitive, pass", () => {
  assert.deepEqual(findDrift(generated, "--color-ink: #07061a;"), []);
});

test("changed value is reported", () => {
  assert.deepEqual(findDrift(generated, "--color-teal: #000000;"), ["--color-teal: #000000 != #19d3c5"]);
});

test("var absent from tokens is reported", () => {
  assert.deepEqual(findDrift(generated, "--color-rose: #ff6b8b;"), ["--color-rose: missing from tokens.css"]);
});
