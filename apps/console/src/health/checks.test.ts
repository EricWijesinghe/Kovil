import { describe, expect, it } from "vitest";
import { HEALTH_CHECKS, controlLink } from "./checks";

describe("health checks", () => {
  it("covers every check the spec requires once", () => {
    const ids = HEALTH_CHECKS.map((c) => c.id);
    expect(new Set(ids).size).toBe(ids.length);
    expect(ids).toEqual(expect.arrayContaining(["db", "queue.depth", "outbox.lag", "webhook.lag", "delivery.rate", "ai.budget_burn", "app.version_distribution", "backup.last", "integration.status"]));
  });

  it("links every setting-controlled check to a dotted lowercase key", () => {
    for (const c of HEALTH_CHECKS) {
      if (c.controlKey !== null) expect(c.controlKey).toMatch(/^[a-z][a-z0-9_]*(\.[a-z0-9_<>]+)+$/);
    }
  });

  it("returns null link for infra-managed checks", () => {
    const db = HEALTH_CHECKS.find((c) => c.id === "db");
    expect(db && controlLink(db)).toBeNull();
  });

  it("lists the probes the server now measures", () => {
    const ids = HEALTH_CHECKS.map((c) => c.id);
    expect(ids).toEqual(expect.arrayContaining(["job.lag", "host.resources", "valkey"]));
  });

  it("encodes the controlling key in the link", () => {
    const ai = HEALTH_CHECKS.find((c) => c.id === "ai.budget_burn");
    expect(ai && controlLink(ai)).toBe("/settings?key=ai.monthly_budget_krw");
  });
});
