import { GlassCard, Txt } from "@kovil/ui";
import type { ReturnView } from "../api/returns";
import { useT } from "../i18n";
import { exchangeShipmentOf } from "./approvedTerms";

/** Prototype c-exchange-shipped: the seller's replacement waybill, shown once the exchange item ships (C-57). */
export function ExchangeShippedCard({ item }: { item: ReturnView }) {
  const { t } = useT();
  const shipment = exchangeShipmentOf(item);
  if (!shipment) return null;
  return (
    <GlassCard>
      <Txt variant="caption" accessibilityRole="header">{t("claim.exchangeShipped.title")}</Txt>
      <Txt>{t("claim.exchangeShipped.courier")}: {t(`sellerCenter.claim.carrier.${shipment.carrier}`)}</Txt>
      <Txt>{t("claim.exchangeShipped.tracking")}: {shipment.trackingNo}</Txt>
    </GlassCard>
  );
}
