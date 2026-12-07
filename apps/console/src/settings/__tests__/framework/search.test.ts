import { searchSettings } from "../../framework/search";
import { ADMIN_CAPS, SPECS } from "./fixtures";

const copy = (key: string) => ({ label: `Label ${key}`, help: `help for ${key}` });

describe("settings search", () => {
  it("excludes keys the caller cannot read, even when the query matches them", () => {
    const hits = searchSettings(SPECS, ADMIN_CAPS, copy, "ops.secret_hidden");
    expect(hits.map((h) => h.key)).not.toContain("ops.secret_hidden");
  });

  it("excludes keys missing from the capability map", () => {
    const hits = searchSettings(SPECS, {}, copy, "checkout");
    expect(hits).toEqual([]);
  });

  it("matches on key, label, help and group, all tokens required", () => {
    expect(searchSettings(SPECS, ADMIN_CAPS, copy, "payment hours").map((h) => h.key)).toEqual(["checkout.payment_request_hours"]);
    expect(searchSettings(SPECS, ADMIN_CAPS, copy, "checkout").length).toBe(1);
    expect(searchSettings(SPECS, ADMIN_CAPS, copy, "   ")).toEqual([]);
  });

  it("caps results at the limit", () => {
    expect(searchSettings(SPECS, ADMIN_CAPS, copy, "t.", 3)).toHaveLength(3);
  });
});
