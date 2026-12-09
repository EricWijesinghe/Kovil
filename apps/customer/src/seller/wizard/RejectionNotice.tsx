import { Button, GlassCard, Txt, color } from "@kovil/ui";
import { useT } from "../../i18n";
import type { SellerProductRef } from "./sellerApi";

/** Shown on a product rejected in review: the reviewer's note and a resubmit action. */
export function RejectionNotice({ product, onResubmit, busy }: { product: SellerProductRef; onResubmit: () => void; busy: boolean }) {
  const { t } = useT();
  return (
    <GlassCard strong>
      <Txt tone={color.danger}>{t(product.status === "TAKEN_DOWN" ? "seller.product.takenDown" : "seller.product.rejected")}</Txt>
      <Txt variant="caption" dim>{product.reviewNote ?? t("seller.product.noReason")}</Txt>
      <Button label={t("seller.product.resubmit")} onPress={onResubmit} busy={busy} />
    </GlassCard>
  );
}
