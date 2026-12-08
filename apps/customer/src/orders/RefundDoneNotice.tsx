import { GlassCard, Icon, Txt, color, formatKrw } from "@kovil/ui";
import type { Order } from "../api/commerceTypes";
import { useT } from "../i18n";

/** Refund complete notice with the amount returned to the buyer (c-refund-done). */
export function RefundDoneNotice({ order }: { order: Order }) {
  const { t } = useT();
  return (
    <GlassCard strong>
      <Icon name="check" size={28} color={color.text} />
      <Txt variant="bodyLg">{t("order.refund.doneTitle")}</Txt>
      <Txt>{t("order.refund.doneAmount", { amount: formatKrw(order.totalKrw) })}</Txt>
      <Txt variant="caption" dim>{t("order.refund.doneNote")}</Txt>
    </GlassCard>
  );
}
