import { describe, expect, it } from "vitest";
import {
  applicationDocState, canRejectDocument, canSubmitReason, documentLinkMsLeft, REASON_MAX, REJECT_REASON_PRESET_KEYS, safeDocumentUrl,
} from "./opsRules";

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

describe("applicationDocState", () => {
  const docs = [
    { docType: "BUSINESS_REG", status: "UPLOADED", reason: null },
    { docType: "SALES_REG", status: "REJECTED", reason: "상호가 달라요" },
  ] as const;

  it("reports an uploaded document as rejectable", () => {
    const state = applicationDocState(docs, "BUSINESS_REG");
    expect(state).toEqual({ status: "UPLOADED", reason: null });
    expect(canRejectDocument(state)).toBe(true);
  });

  it("carries the reason of a rejected document and does not offer a second rejection", () => {
    const state = applicationDocState(docs, "SALES_REG");
    expect(state).toEqual({ status: "REJECTED", reason: "상호가 달라요" });
    expect(canRejectDocument(state)).toBe(false);
  });

  it("treats a document that was never uploaded, or an older payload without documents, as missing", () => {
    expect(applicationDocState([docs[0]], "SALES_REG")).toEqual({ status: "MISSING", reason: null });
    expect(applicationDocState(undefined, "SALES_REG")).toEqual({ status: "MISSING", reason: null });
    expect(canRejectDocument({ status: "MISSING", reason: null })).toBe(false);
  });
});
