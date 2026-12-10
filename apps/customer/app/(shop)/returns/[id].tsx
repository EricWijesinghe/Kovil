import { Badge, Button, Failed, GlassCard, Loading, Screen, Txt, formatKrw } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { getMyReturn, type ReturnView } from "../../../src/api/returns";
import { ClaimRejectedPanel } from "../../../src/returns/ClaimRejectedPanel";
import { AskSellerButton } from "../../../src/orders/AskSellerButton";
import { carrierKo, carrierName } from "../../../src/shipping/carriers";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; item: ReturnView };

/** One return or exchange request with status, refund and pickup details. */
export default function ReturnDetailScreen() {
  const { t } = useT();
  const { id } = useLocalSearchParams<{ id: string }>();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });

  const load = () => {
    if (!token || !id) return;
    setState({ status: "loading" });
    getMyReturn(token, id)
      .then((item) => setState({ status: "ready", item }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token, id]);

  if (state.status === "loading") return <Screen><Loading /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("returns.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  const { item: r } = state;
  return (
    <Screen>
      <Txt variant="title">{t(`returns.kind.${r.kind}`)}</Txt>
      <Badge label={t(`returns.status.${r.status}`)} />
      {token && r.status === "REJECTED" ? (
        <ClaimRejectedPanel token={token} item={r} onUpdated={(item) => setState({ status: "ready", item })} />
      ) : null}
      {r.status === "APPROVED" ? (
        <GlassCard>
          <Txt variant="caption" dim>{t("claim.approved.title")}</Txt>
          <Txt>{t("claim.approved.body")}</Txt>
        </GlassCard>
      ) : null}
      <GlassCard>
        <Txt variant="caption" dim>{t("returns.detail.reason")}</Txt>
        <Txt>{t(`returns.reason.${r.reasonCode}`)} · {t("returns.qty")} {r.qty}</Txt>
        <Txt variant="caption" dim>{t("returns.detail.requested")}: {r.requestedAt.slice(0, 10)}</Txt>
      </GlassCard>
      <GlassCard>
        <Txt variant="caption" dim>{t("returns.detail.pickup")}</Txt>
        <Txt>
          {r.pickupCarrier && r.pickupTrackingNo
            ? t("order.tracking", { carrier: carrierName(r.pickupCarrier, t), trackingNo: r.pickupTrackingNo })
            : t("returns.detail.pickupNone")}
        </Txt>
      </GlassCard>
      {r.kind === "EXCHANGE" && r.exchangeCarrier && r.exchangeTrackingNo ? (
        <GlassCard>
          <Txt variant="bodyLg">{t("returns.exchange.shippedTitle")}</Txt>
          <Txt variant="caption" dim>{t("returns.exchange.shippedBody")}</Txt>
          <Txt>{t("notify.tracking.waybill", { carrier: carrierName(r.exchangeCarrier, t), trackingNo: r.exchangeTrackingNo })}</Txt>
          {carrierKo(r.exchangeCarrier) ? <Txt variant="caption" dim>{carrierKo(r.exchangeCarrier)}</Txt> : null}
          <Button label={t("returns.exchange.track")} kind="glass" onPress={() => router.push({ pathname: "/(shop)/orders/tracking", params: { id: r.orderId } })} />
          <AskSellerButton token={token} sellerId={r.sellerId} />
        </GlassCard>
      ) : null}
      {r.refundAmountKrw !== null ? (
        <GlassCard strong>
          <Txt>{t("returns.detail.refund")}: {formatKrw(r.refundAmountKrw)}</Txt>
        </GlassCard>
      ) : null}
    </Screen>
  );
}
