import { describe, expect, it } from "vitest";
import { customerCenterContact } from "./customerCenter";

describe("customerCenterContact", () => {
  it("keeps trimmed values that are set", () => {
    expect(customerCenterContact({ email: " cs@example.test ", phone: "  " })).toEqual({ email: "cs@example.test" });
  });

  it("returns nothing when no contact is configured", () => {
    expect(customerCenterContact({ email: undefined, phone: undefined })).toEqual({});
  });
});
