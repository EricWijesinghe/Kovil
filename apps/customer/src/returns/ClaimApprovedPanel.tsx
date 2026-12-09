import { GlassCard, Txt } from "@kovil/ui";
import { useT } from "../i18n";
import type { ReturnView } from "../api/returns";

/** Approved claim: where and how to send the item back. The address stays in Korean for the courier. */
export function ClaimApprovedPanel({ item }: { item: ReturnView }) {
  const { t } = useT();
  return (
    <GlassCard>
      <Txt variant="caption" dim>{t("claim.approved.title")}</Txt>
      <Txt>{t("claim.approved.body")}</Txt>
      <Txt variant="caption" dim>{t("claim.approved.addressLabel")}</Txt>
      <Txt>{item.returnAddress ?? t("claim.approved.addressNone")}</Txt>
      <Txt variant="caption" dim>{t("claim.approved.method")}</Txt>
    </GlassCard>
  );
}
