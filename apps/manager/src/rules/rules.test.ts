import { describe, expect, it } from "vitest";
import type { TrustReport } from "../api/trust";
import {
  orderSearchParams,
  REASON_MAX,
  REVEAL_LABEL_ROOM,
  REVEAL_NOTE_MAX,
  revealReason,
  validOrderSearch,
  parsePositiveInt,
  validNotice,
  validReason,
  validRefund,
  validReply,
  validSearch,
  validTakedown,
} from "./forms";
import { groupOpenProductReports, openUserReports } from "./reports";
import { runAll } from "./settle";
import { hoursSince, kstDay, kstStamp, oldestFirst } from "./time";

describe("forms", () => {
  it("requires a non-blank reason within the limit", () => {
    expect(validReason("  ")).toBe(false);
    expect(validReason("서류 누락")).toBe(true);
    expect(validReason("x".repeat(501))).toBe(false);
  });

  it("parses whole positive numbers only", () => {
    expect(parsePositiveInt("58,920")).toBe(58920);
    expect(parsePositiveInt("0")).toBeNull();
    expect(parsePositiveInt("-5")).toBeNull();
    expect(parsePositiveInt("1.5")).toBeNull();
    expect(parsePositiveInt("")).toBeNull();
  });

  it("caps a discretionary refund at the refundable amount", () => {
    expect(validRefund("58920", "불량 확인", 58920)).toBe(true);
    expect(validRefund("58921", "불량 확인", 58920)).toBe(false);
    expect(validRefund("1000", "불량 확인", null)).toBe(true);
    expect(validRefund("1000", " ", null)).toBe(false);
  });

  it("needs a memo only for OTHER takedowns", () => {
    expect(validTakedown("", "")).toBe(false);
    expect(validTakedown("PRICING_ERROR", "")).toBe(true);
    expect(validTakedown("OTHER", "")).toBe(false);
    expect(validTakedown("OTHER", "사유")).toBe(true);
  });

  it("checks replies, notices and searches", () => {
    expect(validReply("x".repeat(2000))).toBe(true);
    expect(validReply("x".repeat(2001))).toBe(false);
    expect(validNotice("설 연휴 배송 안내", "본문")).toBe(true);
    expect(validNotice("", "본문")).toBe(false);
    expect(validSearch("m")).toBe(false);
    expect(validSearch("mi")).toBe(true);
  });
});

describe("order search", () => {
  it("sends KV order numbers as orderNo and everything else as tracking", () => {
    expect(orderSearchParams(" kv-20261213-000123 ")).toEqual({ orderNo: "KV-20261213-000123" });
    expect(orderSearchParams("5120 0331-8842")).toEqual({ trackingNo: "512003318842" });
  });

  it("needs four characters", () => {
    expect(validOrderSearch("KV-")).toBe(false);
    expect(validOrderSearch("KV-2")).toBe(true);
  });
});

describe("time", () => {
  it("uses the Seoul calendar day", () => {
    expect(kstDay(new Date("2026-12-13T15:30:00Z"))).toBe("2026-12-14");
    expect(kstDay(new Date("2026-12-13T14:59:00Z"))).toBe("2026-12-13");
  });

  it("stamps in KST and tolerates missing values", () => {
    expect(kstStamp("2026-12-08T06:40:00Z")).toBe("12/08 15:40");
    expect(kstStamp(null)).toBe("-");
    expect(kstStamp("nope")).toBe("-");
  });

  it("counts whole hours and sorts oldest first", () => {
    const now = Date.parse("2026-12-08T12:00:00Z");
    expect(hoursSince("2026-12-08T09:30:00Z", now)).toBe(2);
    expect(hoursSince("2026-12-09T00:00:00Z", now)).toBe(0);
    expect(oldestFirst([{ at: "b" }, { at: "a" }], (r) => r.at).map((r) => r.at)).toEqual(["a", "b"]);
  });
});

describe("reports", () => {
  const r = (id: string, target: string, at: string, over: Partial<TrustReport> = {}): TrustReport => ({
    id,
    subjectType: "PRODUCT",
    targetPublicId: target,
    reason: "COUNTERFEIT",
    status: "OPEN",
    createdAt: at,
    ...over,
  });

  it("groups open product reports per product, oldest first", () => {
    const groups = groupOpenProductReports([
      r("1", "P2", "2026-12-08"),
      r("2", "P1", "2026-12-07"),
      r("3", "P2", "2026-12-06", { reason: "FRAUD" }),
      r("4", "P1", "2026-12-01", { status: "DISMISSED" }),
      r("5", "U1", "2026-12-01", { subjectType: "USER" }),
    ]);
    expect(groups.map((g) => g.targetPublicId)).toEqual(["P2", "P1"]);
    expect(groups[0]).toMatchObject({
      reportIds: ["1", "3"],
      firstReportedAt: "2026-12-06",
      reasons: ["COUNTERFEIT", "FRAUD"],
    });
  });

  it("lists open user reports", () => {
    expect(
      openUserReports([
        r("5", "U1", "x", { subjectType: "USER" }),
        r("6", "U2", "x", { subjectType: "USER", status: "ACTIONED" }),
      ]).map((x) => x.id),
    ).toEqual(["5"]);
  });
});

describe("runAll", () => {
  it("runs every call and rethrows the first failure", async () => {
    const seen: string[] = [];
    const boom = new Error("x");
    await expect(
      runAll(["a", "b", "c"], async (id) => {
        seen.push(id);
        if (id === "b") throw boom;
      }),
    ).rejects.toBe(boom);
    expect(seen).toEqual(["a", "b", "c"]);
    await expect(runAll(["a"], async () => undefined)).resolves.toBeUndefined();
  });
});

describe("revealReason", () => {
  it("prefixes the coded label and stays within the server cap", () => {
    expect(revealReason("고객 문의", "  ")).toBe("고객 문의");
    expect(revealReason("기타", " 배송 확인 ")).toBe("기타: 배송 확인");
    expect(
      revealReason("x".repeat(REVEAL_LABEL_ROOM), "y".repeat(REVEAL_NOTE_MAX)).length,
    ).toBeLessThanOrEqual(REASON_MAX);
  });
});
