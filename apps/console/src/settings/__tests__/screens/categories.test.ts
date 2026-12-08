import { describe, expect, it } from "vitest";
import { categoriesOf } from "../../schema/categories";
import type { Capabilities, SettingSpec } from "../../schema/types";

const spec = (key: string, group: string): SettingSpec => ({
  key,
  group,
  type: "INT",
  default: 0,
  scope: "GLOBAL",
  editors: ["ADMIN"],
  critical: false,
  dangerDirection: "NONE",
  applies: "INSTANT",
});

const read = { read: true, write: false, stepUp: false, changeRequest: false };
const hidden = { read: false, write: false, stepUp: false, changeRequest: false };

describe("categoriesOf", () => {
  it("lists only groups with at least one readable key, in spec order", () => {
    const specs = [spec("data.retention.logs_days", "data"), spec("store.name", "store"), spec("ai.enabled", "ai"), spec("store.x", "store")];
    const caps: Capabilities = {
      "data.retention.logs_days": read,
      "store.name": read,
      "store.x": read,
      "ai.enabled": hidden,
    };
    expect(categoriesOf(specs, caps)).toEqual([
      { group: "store", count: 2 },
      { group: "data", count: 1 },
    ]);
  });

  it("sorts groups outside the spec list last, alphabetically", () => {
    const specs = [spec("zeta.a", "zeta"), spec("alpha.a", "alpha"), spec("store.x", "store")];
    const caps: Capabilities = { "zeta.a": read, "alpha.a": read, "store.x": read };
    expect(categoriesOf(specs, caps).map((c) => c.group)).toEqual(["store", "alpha", "zeta"]);
  });
});
