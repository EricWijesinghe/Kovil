import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";
import { parse } from "yaml";

const spec = parse(readFileSync(join(dirname(fileURLToPath(import.meta.url)), "..", "openapi.yaml"), "utf8"));

test("OpenAPI 3.1 with only the health path in P0", () => {
  assert.match(spec.openapi, /^3\.1\./);
  assert.deepEqual(Object.keys(spec.paths), ["/v1/health"]);
});

test("Problem schema requires RFC 9457 fields plus stable code", () => {
  assert.deepEqual(spec.components.schemas.Problem.required, ["type", "title", "status", "code"]);
});

test("Idempotency-Key and cursor pagination components exist", () => {
  assert.ok(spec.components.headers.IdempotencyKey);
  assert.equal(spec.components.parameters.Limit.schema.$ref, "#/components/schemas/Limit");
  assert.equal(spec.components.schemas.Limit.maximum, 100);
});
