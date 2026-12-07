import { describe, expect, it } from "vitest";
import { assigneeInput, canStaffReply, slaState } from "./supportRules";

const NOW = Date.parse("2027-03-01T03:00:00Z");
const due = (minutes: number) => new Date(NOW + minutes * 60_000).toISOString();

describe("slaState", () => {
  it("is ok well before the first-response target", () => {
    expect(slaState(due(300), null, "OPEN", NOW)).toBe("ok");
  });

  it("is at risk within the last hour", () => {
    expect(slaState(due(30), null, "OPEN", NOW)).toBe("atRisk");
  });

  it("is breached after the target without a response", () => {
    expect(slaState(due(-1), null, "OPEN", NOW)).toBe("breached");
  });

  it("is ok once staff has responded and done when resolved", () => {
    expect(slaState(due(-1), due(-5), "IN_PROGRESS", NOW)).toBe("ok");
    expect(slaState(due(-1), null, "RESOLVED", NOW)).toBe("done");
  });
});

describe("staff rules", () => {
  it("blocks replies on closed tickets", () => {
    expect(canStaffReply("CLOSED")).toBe(false);
    expect(canStaffReply("WAITING_CUSTOMER")).toBe(true);
  });

  it("treats blank assignee input as unassign", () => {
    expect(assigneeInput("   ")).toBeNull();
    expect(assigneeInput(" 0190-x ")).toBe("0190-x");
  });
});
