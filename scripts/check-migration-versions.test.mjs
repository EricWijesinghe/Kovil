import assert from "node:assert/strict";
import { test } from "node:test";
import { duplicateVersions, lowVersionAdditions, maxVersion, versionOf } from "./check-migration-versions.mjs";

test("parses Flyway version from file name", () => {
  assert.equal(versionOf("db/migration/V6003__fashion_categories.sql"), 6003);
  assert.equal(versionOf("db/migration/README.md"), null);
});

test("flags added versions at or below base max, passes above", () => {
  const added = ["x/V103__a.sql", "x/V6100__b.sql", "x/V6003__c.sql"];
  assert.deepEqual(lowVersionAdditions(added, 6003).map((f) => f.version), [103, 6003]);
  assert.deepEqual(lowVersionAdditions(["x/V6004__d.sql"], 6003), []);
});

test("base max ignores non-migration files", () => {
  assert.equal(maxVersion(["x/V93__a.sql", "x/V6003__b.sql", "x/notes.txt"]), 6003);
});

test("flags versions shared by two files, ignores unique ones", () => {
  const paths = ["x/V10395__a.sql", "x/V10396__b.sql", "x/V10395__c.sql", "x/notes.txt"];
  assert.deepEqual(duplicateVersions(paths), [{ version: 10395, paths: ["x/V10395__a.sql", "x/V10395__c.sql"] }]);
  assert.deepEqual(duplicateVersions(["x/V1__a.sql", "x/V2__b.sql"]), []);
});
