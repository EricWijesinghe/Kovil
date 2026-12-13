import { describe, expect, it } from "vitest";
import type { SellerApplication } from "../api/sellerMoney";
import { applyView, myPageSellerEntry } from "./applyView";

const app = (status: SellerApplication["status"], reviewNote: string | null = null): SellerApplication => ({
  id: "a1",
  status,
  reviewNote,
  submittedAt: "2026-12-08T15:20:00+09:00",
  updatedAt: "2026-12-08T15:20:00+09:00",
});

describe("applyView", () => {
  it("shows the form when nothing was submitted", () => {
    expect(applyView(null, false)).toEqual({ kind: "form" });
  });

  it("shows the review state while the application is open", () => {
    expect(applyView(app("REQUESTED"), false)).toEqual({ kind: "review", submittedAt: "2026-12-08T15:20:00+09:00" });
    expect(applyView(app("VERIFYING"), false).kind).toBe("review");
  });

  it("shows the reviewer's reason on a rejection", () => {
    expect(applyView(app("REJECTED", "상호가 달라요"), false)).toEqual({ kind: "rejected", reason: "상호가 달라요" });
  });

  it("asks for a session refresh when approval has not reached the token yet", () => {
    expect(applyView(app("APPROVED"), false)).toEqual({ kind: "approved", needsRoleRefresh: true });
    expect(applyView(app("APPROVED"), true)).toEqual({ kind: "approved", needsRoleRefresh: false });
  });
});

describe("myPageSellerEntry", () => {
  it("offers seller mode to sellers and the application to everyone else", () => {
    expect(myPageSellerEntry(true)).toEqual({ labelKey: "shop.sellerMode", href: "/seller" });
    expect(myPageSellerEntry(false)).toEqual({ labelKey: "shop.becomeSeller", href: "/seller/onboarding/status" });
  });
});
