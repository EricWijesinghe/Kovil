import { describe, expect, it } from "vitest";
import type { TelecomListing } from "../api/telecom";
import { activationBucket, dataGb, parseStayDays, sortForCompare } from "./telecomMath";

const listing = (id: string, priceKrw: number, eligible: boolean | null): TelecomListing => ({
  id, partnerCode: "HIREVISA", partnerName: "HireVisa SIM", sku: id, productKind: "USIM",
  fulfillment: "PARTNER", title: id, dataMb: null, validityDays: 30, priceKrw,
  activationMinutes: 0, eligible, ineligibleReasons: eligible === false ? ["VISA_TYPE"] : null,
});

describe("parseStayDays", () => {
  it("accepts whole day counts within the cap", () => {
    expect(parseStayDays(" 30 ")).toBe(30);
    expect(parseStayDays("3650")).toBe(3650);
  });

  it("rejects negatives, decimals, empty and over-cap values", () => {
    expect(parseStayDays("")).toBeNull();
    expect(parseStayDays("-1")).toBeNull();
    expect(parseStayDays("1.5")).toBeNull();
    expect(parseStayDays("3651")).toBeNull();
  });
});

describe("sortForCompare", () => {
  it("puts eligible first, unknown next, ineligible last, cheapest first within a group", () => {
    const sorted = sortForCompare([
      listing("no-cheap", 1000, false),
      listing("yes-dear", 9000, true),
      listing("yes-cheap", 5000, true),
      listing("unknown", 2000, null),
    ]);
    expect(sorted.map((l) => l.id)).toEqual(["yes-cheap", "yes-dear", "unknown", "no-cheap"]);
  });
});

describe("activationBucket and dataGb", () => {
  it("buckets activation minutes", () => {
    expect(activationBucket(0)).toBe("INSTANT");
    expect(activationBucket(59)).toBe("UNDER_HOUR");
    expect(activationBucket(60)).toBe("UNDER_DAY");
    expect(activationBucket(1440)).toBe("DAYS");
  });

  it("converts MB to one-decimal GB and keeps unlimited as null", () => {
    expect(dataGb(1536)).toBe(1.5);
    expect(dataGb(null)).toBeNull();
  });
});
