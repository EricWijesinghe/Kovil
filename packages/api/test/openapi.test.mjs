import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";
import { parse } from "yaml";

const spec = parse(readFileSync(join(dirname(fileURLToPath(import.meta.url)), "..", "openapi.yaml"), "utf8"));

test("OpenAPI 3.1, every path versioned under /v1 and every operation has an operationId", () => {
  assert.match(spec.openapi, /^3\.1\./);
  for (const [path, ops] of Object.entries(spec.paths)) {
    assert.match(path, /^\/v1\//);
    for (const [m, op] of Object.entries(ops)) if (m !== "parameters") assert.ok(op.operationId, `${m} ${path}`);
  }
});

test("Problem schema requires RFC 9457 fields plus stable code", () => {
  assert.deepEqual(spec.components.schemas.Problem.required, ["type", "title", "status", "code"]);
});

test("Idempotency-Key and cursor pagination components exist", () => {
  assert.ok(spec.components.parameters.IdempotencyKey);
  assert.equal(spec.components.parameters.Limit.schema.$ref, "#/components/schemas/Limit");
  assert.equal(spec.components.schemas.Limit.maximum, 100);
});
