import { describe, expect, it } from "vitest";
import { contactHref, formatPercent, soldOutOverLimit } from "./sellerMetrics";

describe("soldOutOverLimit", () => {
  it("is false at exactly the limit", () => {
    expect(soldOutOverLimit({ soldOutRatePercent: 5, soldOutLimitPercent: 5 })).toBe(false);
  });

  it("is true above the limit", () => {
    expect(soldOutOverLimit({ soldOutRatePercent: 5.1, soldOutLimitPercent: 5 })).toBe(true);
  });
});

describe("formatPercent", () => {
  it("shows one decimal", () => {
    expect(formatPercent(3.1)).toBe("3.1%");
    expect(formatPercent(0)).toBe("0.0%");
  });
});

describe("contactHref", () => {
  it("uses mailto for an address", () => {
    expect(contactHref(" hello@haneul.example ")).toBe("mailto:hello@haneul.example");
  });

  it("uses tel with digits only for a phone number", () => {
    expect(contactHref("010-2345-6789")).toBe("tel:01023456789");
    expect(contactHref("+82 10 2345 6789")).toBe("tel:+821023456789");
  });

  it("returns null for blank or non-dialable text", () => {
    expect(contactHref("   ")).toBeNull();
    expect(contactHref("---")).toBeNull();
  });
});
