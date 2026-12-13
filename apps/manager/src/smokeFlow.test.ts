import { readdirSync, readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";
import { describe, expect, it } from "vitest";

// Keeps the Maestro smoke flow honest in PR CI (Maestro itself runs nightly/RC on devices): every selector it uses
// must exist in the Manager sources, so a renamed testID fails here instead of on a device farm.
const here = dirname(fileURLToPath(import.meta.url));
const appRoot = join(here, "..");
const flow = readFileSync(join(appRoot, "..", "..", "e2e", "mobile", "flows", "manager-smoke.yaml"), "utf8");

const sources = (dir: string): string[] =>
  readdirSync(dir, { withFileTypes: true }).flatMap((e) => {
    const p = join(dir, e.name);
    if (e.isDirectory()) return sources(p);
    return /\.tsx?$/.test(e.name) && !e.name.includes(".test.") ? [readFileSync(p, "utf8")] : [];
  });

const code = [...sources(join(appRoot, "app")), ...sources(join(appRoot, "src"))].join("\n");
const literal = new Set(
  [...code.matchAll(/(?:testID|tabBarButtonTestID)[=:]\s*"([\w-]+)"/g)].map((m) => m[1]),
);
const prefixes = [...code.matchAll(/testID=\{`([\w-]+)\$\{/g)].map((m) => m[1] ?? "");

const exists = (id: string): boolean =>
  literal.has(id) || prefixes.some((p) => id.startsWith(p) && code.includes(`"${id.slice(p.length)}"`));

describe("Maestro manager-smoke flow", () => {
  const ids = [...flow.matchAll(/id:\s*"([\w-]+)"/g)].map((m) => m[1] ?? "");

  it("uses selectors", () => {
    expect(ids.length).toBeGreaterThan(5);
  });

  it.each(ids)("selector %s exists in apps/manager", (id) => {
    expect(exists(id)).toBe(true);
  });

  it("never embeds credentials", () => {
    expect(flow).not.toMatch(/@kovil\.style|\b\d{6}\b/);
  });
});
