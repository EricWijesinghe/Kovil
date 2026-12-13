import { describe, expect, it } from "vitest";
import { docsProvided, docTone } from "./kyc";

describe("kyc", () => {
  const kyc = {
    level: "L1" as const,
    bizRegNoMasked: "*******123",
    salesRegNo: null,
    documents: [
      { type: "BUSINESS_REG", status: "PENDING_REVIEW" },
      { type: "SALES_REG", status: "NOT_PROVIDED" },
      { type: "EKYC_L2", status: "NOT_STARTED" },
    ],
  };

  it("counts provided documents", () => {
    expect(docsProvided(kyc)).toEqual({ done: 1, total: 3 });
  });

  it("colours document states", () => {
    expect(docTone("VERIFIED")).toBe("green");
    expect(docTone("REJECTED")).toBe("red");
    expect(docTone("NOT_PROVIDED")).toBe("gray");
    expect(docTone("SUBMITTED")).toBe("amber");
  });
});
