import { krHelpLines, needsKrGuide } from "../checkout/krGuide";
import type { PayMethodCode } from "./methods";
import type { PgOverlaySpec } from "./pgOverlay";

type T = (key: string, vars?: Record<string, string | number>) => string;

/** Overlay for the method being paid: KRW amount + bank verification for overseas cards, English help for Korean flows. */
export const pgOverlayFor = (code: PayMethodCode, amountText: string, t: T): PgOverlaySpec | null => {
  if (code === "OVERSEAS_CARD") {
    return {
      placement: "top",
      title: t("payment.threeDs.title", { amount: amountText }),
      lines: [t("payment.threeDs.verify"), t("payment.threeDs.verifyBody")],
    };
  }
  if (needsKrGuide(code)) {
    return { placement: "bottom", title: t("payment.krGuide.helpChip"), lines: krHelpLines(t) };
  }
  return null;
};
