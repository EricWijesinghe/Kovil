import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

const tokens = JSON.parse(readFileSync(join(dirname(fileURLToPath(import.meta.url)), "..", "tokens.json"), "utf8"));

test("saffron is used only on dark surfaces (ADR-030)", () => {
  assert.equal(tokens.surface.dark.cta.$value, "{color.saffron}");
  assert.equal(JSON.stringify(tokens.surface.light).includes("color.saffron"), false);
});

test("aurora base matches ADR-030 indigo to teal", () => {
  assert.equal(tokens.color.aurora.start.$value, "#1B1446");
  assert.equal(tokens.color.aurora.end.$value, "#0FB5AE");
});
