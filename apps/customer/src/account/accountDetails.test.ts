import { beforeEach, describe, expect, it, vi } from "vitest";

vi.mock("../api/commerce", () => ({
  getMyAccount: vi.fn(),
  listMyConsents: vi.fn(),
}));

import { getMyAccount, listMyConsents } from "../api/commerce";
import { loadAccountDetails, marketingGranted, signUpLabelKey } from "./accountDetails";

describe("loadAccountDetails", () => {
  beforeEach(() => {
    vi.mocked(getMyAccount).mockResolvedValue({ signUpMethod: "KAKAO", maskedPhone: "***-****-5678" });
    vi.mocked(listMyConsents).mockResolvedValue({
      items: [{ kind: "MARKETING", version: "1.0", grantedAt: "2026-12-01T00:00:00Z", withdrawnAt: null }],
    });
  });

  it("combines the account profile with the consent records", async () => {
    const details = await loadAccountDetails("tok");

    expect(getMyAccount).toHaveBeenCalledWith("tok");
    expect(listMyConsents).toHaveBeenCalledWith("tok");
    expect(details.signUpMethod).toBe("KAKAO");
    expect(details.maskedPhone).toBe("***-****-5678");
    expect(details.consents).toHaveLength(1);
  });

  it("keeps a null phone when none is on file", async () => {
    vi.mocked(getMyAccount).mockResolvedValue({ signUpMethod: "EMAIL", maskedPhone: null });

    const details = await loadAccountDetails("tok");

    expect(details.maskedPhone).toBeNull();
  });

  it("rejects when either request fails so the screen can show its error state", async () => {
    vi.mocked(listMyConsents).mockRejectedValue(new Error("offline"));

    await expect(loadAccountDetails("tok")).rejects.toThrow("offline");
  });
});

describe("marketingGranted", () => {
  const grant = { kind: "MARKETING" as const, version: "1.0", grantedAt: "2026-12-01T00:00:00Z" };

  it("is false with no marketing record", () => {
    expect(marketingGranted([])).toBe(false);
  });

  it("is true for an active grant and false once withdrawn", () => {
    expect(marketingGranted([grant])).toBe(true);
    expect(marketingGranted([{ ...grant, withdrawnAt: "2026-12-05T00:00:00Z" }])).toBe(false);
  });
});

describe("signUpLabelKey", () => {
  it("maps each sign-up method to its label key", () => {
    expect(signUpLabelKey("KAKAO")).toBe("mypage.account.signUp.KAKAO");
    expect(signUpLabelKey("PHONE")).toBe("mypage.account.signUp.PHONE");
  });
});
