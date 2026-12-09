import { Button, GlassCard, Txt } from "@kovil/ui";
import { useT } from "../i18n";
import { AskSellerButton } from "./AskSellerButton";

/** Late-dispatch notice above order detail: the seller chat and a cancel request (c-order-delayed). */
export function ShipDelayNotice({ token, sellerId, onRequestCancel }: { token: string | undefined; sellerId: string; onRequestCancel: () => void }) {
  const { t } = useT();
  return (
    <GlassCard strong>
      <Txt variant="bodyLg">{t("order.delay.title")}</Txt>
      <Txt variant="caption" dim>{t("order.delay.body")}</Txt>
      <AskSellerButton token={token} sellerId={sellerId} />
      <Button label={t("order.delay.requestCancel")} kind="glass" onPress={onRequestCancel} />
    </GlassCard>
  );
}
