import { describe, expect, it } from "vitest";
import { canReapply, documentSlots, showsDocumentSlots } from "./slotModel";

const rejectedApp = {
  status: "REJECTED" as const,
  documents: [
    { docType: "BUSINESS_REG" as const, status: "UPLOADED" as const, reason: null },
    { docType: "SALES_REG" as const, status: "REJECTED" as const, reason: "상호가 사업자등록증과 달라요." },
  ],
};

describe("documentSlots (S-02)", () => {
  it("lists every onboarding slot in a fixed order with the reviewer's reason on the rejected one", () => {
    expect(documentSlots(rejectedApp)).toEqual([
      { docType: "BUSINESS_REG", state: "UPLOADED", reason: null, canReupload: false },
      { docType: "SALES_REG", state: "REJECTED", reason: "상호가 사업자등록증과 달라요.", canReupload: true },
    ]);
  });

  it("shows a slot that was never uploaded as missing, and tolerates a payload without documents", () => {
    expect(documentSlots({ status: "REJECTED" })).toEqual([
      { docType: "BUSINESS_REG", state: "MISSING", reason: null, canReupload: false },
      { docType: "SALES_REG", state: "MISSING", reason: null, canReupload: false },
    ]);
  });

  it("lists the bank-book slot only once a bank-book copy was uploaded", () => {
    const withBankBook = {
      status: "VERIFYING" as const,
      documents: [{ docType: "BANK_BOOK" as const, status: "REJECTED" as const, reason: "예금주가 달라요." }],
    };
    expect(documentSlots(withBankBook).map((s) => s.docType)).toEqual(["BUSINESS_REG", "SALES_REG", "BANK_BOOK"]);
    expect(documentSlots(withBankBook)[2]).toEqual({ docType: "BANK_BOOK", state: "REJECTED", reason: "예금주가 달라요.", canReupload: true });
  });

  it("never offers a re-upload on an approved application", () => {
    const approved = { ...rejectedApp, status: "APPROVED" as const };
    expect(documentSlots(approved).some((s) => s.canReupload)).toBe(false);
  });
});

describe("showsDocumentSlots", () => {
  it("shows the slots for a rejected application or any rejected document, not for a clean review", () => {
    expect(showsDocumentSlots(rejectedApp)).toBe(true);
    expect(showsDocumentSlots({ status: "REJECTED" })).toBe(true);
    expect(showsDocumentSlots({ status: "VERIFYING", documents: [{ docType: "BUSINESS_REG", status: "UPLOADED", reason: null }] })).toBe(false);
  });
});

describe("canReapply", () => {
  it("waits until every rejected document is uploaded again", () => {
    expect(canReapply(rejectedApp)).toBe(false);
    const fixed = { status: "REJECTED" as const, documents: rejectedApp.documents.map((d) => ({ ...d, status: "UPLOADED" as const, reason: null })) };
    expect(canReapply(fixed)).toBe(true);
  });

  it("only applies to a rejected application", () => {
    expect(canReapply({ status: "VERIFYING" })).toBe(false);
    expect(canReapply({ status: "APPROVED" })).toBe(false);
  });
});
