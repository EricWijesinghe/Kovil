import { GlassCard, Txt, formatKrw } from "@kovil/ui";
import type { ReturnView } from "../api/returns";
import { useT } from "../i18n";
import { returnTermsOf } from "./approvedTerms";

/** Seller-approved return address for the courier, with the Korean original and the return fee (C-57). */
export function ReturnAddressCard({ item }: { item: ReturnView }) {
  const { t } = useT();
  const terms = returnTermsOf(item);
  if (!terms) return null;
  return (
    <GlassCard>
      <Txt variant="caption" dim>{t("claim.approved.title")}</Txt>
      <Txt>{t("claim.approved.body")}</Txt>
      <Txt variant="caption" dim>{t("claim.approved.koreanOriginal")}</Txt>
      <Txt>{terms.address}</Txt>
      <Txt>{t("claim.approved.how")}</Txt>
      <Txt>{t("claim.approved.fee", { amount: formatKrw(terms.feeKrw) })}</Txt>
    </GlassCard>
  );
}
