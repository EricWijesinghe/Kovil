import { describe, expect, it } from "vitest";
import { canApprove, canSubmitReason, documentLinkMsLeft, REVIEW_CHECKLIST_KEYS, REASON_MAX, REJECT_REASON_PRESET_KEYS, safeDocumentUrl } from "./opsRules";

describe("canSubmitReason", () => {
  it("rejects blank and whitespace-only reasons", () => {
    expect(canSubmitReason("")).toBe(false);
    expect(canSubmitReason("   ")).toBe(false);
  });

  it("accepts reasons up to the server limit", () => {
    expect(canSubmitReason("ok")).toBe(true);
    expect(canSubmitReason("a".repeat(REASON_MAX))).toBe(true);
    expect(canSubmitReason("a".repeat(REASON_MAX + 1))).toBe(false);
  });
});

describe("REJECT_REASON_PRESET_KEYS", () => {
  it("offers the four rejection presets, ending with a free-text option", () => {
    expect(REJECT_REASON_PRESET_KEYS).toEqual(["missingDocs", "nameMismatch", "bannedCategory", "other"]);
  });
});

describe("safeDocumentUrl", () => {
  it("keeps https presigned links", () => {
    expect(safeDocumentUrl("https://bucket.s3.ap-northeast-2.amazonaws.com/doc?X-Amz-Signature=x")).toBe(
      "https://bucket.s3.ap-northeast-2.amazonaws.com/doc?X-Amz-Signature=x",
    );
  });
  it("refuses script, data, plain http and malformed values", () => {
    expect(safeDocumentUrl("javascript:alert(1)")).toBeNull();
    expect(safeDocumentUrl("data:image/png;base64,AAAA")).toBeNull();
    expect(safeDocumentUrl("http://bucket.example/doc")).toBeNull();
    expect(safeDocumentUrl("not a url")).toBeNull();
  });
});

describe("documentLinkMsLeft", () => {
  const now = Date.parse("2026-12-13T03:00:00Z");
  it("counts down to the link expiry", () => {
    expect(documentLinkMsLeft("2026-12-13T03:05:00Z", now)).toBe(300_000);
  });
  it("is zero for an expired or unreadable expiry", () => {
    expect(documentLinkMsLeft("2026-12-13T02:59:00Z", now)).toBe(0);
    expect(documentLinkMsLeft("garbage", now)).toBe(0);
  });
});

describe("onboarding review checklist", () => {
  it("lists the five checks staff confirm before approving", () => {
    expect(REVIEW_CHECKLIST_KEYS).toEqual(["docsComplete", "nameMatches", "bizNoMatches", "accountHolderMatches", "categoryAllowed"]);
  });

  it("allows approval only when every check is ticked", () => {
    expect(canApprove(new Set())).toBe(false);
    expect(canApprove(new Set(REVIEW_CHECKLIST_KEYS.slice(1)))).toBe(false);
    expect(canApprove(new Set(REVIEW_CHECKLIST_KEYS))).toBe(true);
  });
});
