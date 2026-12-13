import { describe, expect, it } from "vitest";
import { applicantDestination, mustAgreeTerms } from "./logic";

describe("applicantDestination", () => {
  it("sends a rejected applicant to the reason screen, whatever the terms state", () => {
    expect(applicantDestination("REJECTED", null)).toBe("rejected");
    expect(applicantDestination("REJECTED", false)).toBe("rejected");
  });

  it("sends an approved seller who has not agreed to the terms gate first", () => {
    expect(applicantDestination("APPROVED", false)).toBe("terms");
  });

  it("lets an approved seller who agreed, or whose terms state is unknown, into the wizard", () => {
    expect(applicantDestination("APPROVED", true)).toBe("wizard");
    expect(applicantDestination("APPROVED", null)).toBe("wizard");
  });

  it("keeps an open or missing application in the wizard", () => {
    expect(applicantDestination("REQUESTED", null)).toBe("wizard");
    expect(applicantDestination("VERIFYING", false)).toBe("wizard");
    expect(applicantDestination(null, null)).toBe("wizard");
  });
});

describe("mustAgreeTerms", () => {
  it("blocks only a known not-agreed state", () => {
    expect(mustAgreeTerms(false)).toBe(true);
    expect(mustAgreeTerms(true)).toBe(false);
    expect(mustAgreeTerms(null)).toBe(false);
  });
});
