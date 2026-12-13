import { test } from "node:test";
import assert from "node:assert/strict";
import { compareLocks, digestOf } from "./logo-lock.mjs";

test("text digest ignores CRLF vs LF", () => {
  assert.equal(digestOf("a.svg", Buffer.from("<svg>\r\n</svg>")), digestOf("a.svg", Buffer.from("<svg>\n</svg>")));
});

test("binary digest is byte-exact", () => {
  assert.notEqual(digestOf("a.png", Buffer.from([1, 2])), digestOf("a.png", Buffer.from([1, 3])));
});

test("reports changed, missing and unpinned assets", () => {
  const problems = compareLocks({ "a.png": "x", "b.png": "y" }, { "a.png": "z", "c.png": "w" });
  assert.equal(problems.length, 3);
  assert.match(problems.join("\n"), /changed: a\.png/);
  assert.match(problems.join("\n"), /missing: b\.png/);
  assert.match(problems.join("\n"), /unpinned new asset: c\.png/);
});

test("no problems when everything matches", () => {
  assert.deepEqual(compareLocks({ "a.png": "x" }, { "a.png": "x" }), []);
});
