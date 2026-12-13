import { describe, expect, it } from "vitest";
import { pgOverlayFor } from "./pgOverlaySpec";

const t = (key: string, vars?: Record<string, string | number>) => (vars ? `${key}:${JSON.stringify(vars)}` : key);

describe("pgOverlayFor", () => {
  it("shows the KRW amount and bank verification on top for overseas cards", () => {
    expect(pgOverlayFor("OVERSEAS_CARD", "₩79,920", t)).toEqual({
      placement: "top",
      title: 'payment.threeDs.title:{"amount":"₩79,920"}',
      lines: ["payment.threeDs.verify", "payment.threeDs.verifyBody"],
    });
  });

  it("shows the English help chip at the bottom for Korean card and bank transfer", () => {
    const spec = pgOverlayFor("KOREAN_CARD", "₩1", t);
    expect(spec?.placement).toBe("bottom");
    expect(spec?.title).toBe("payment.krGuide.helpChip");
    expect(spec?.lines).toHaveLength(4);
    expect(pgOverlayFor("BANK_TRANSFER", "₩1", t)?.placement).toBe("bottom");
  });

  it("has no overlay for other methods", () => {
    expect(pgOverlayFor("KAKAO_PAY", "₩1", t)).toBeNull();
  });
});
