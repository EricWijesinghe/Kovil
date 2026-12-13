import { Badge, Failed, GlassCard, Loading, Screen, Txt, formatKrw } from "@kovil/ui";
import { useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { getMyReturn, type ReturnView } from "../../../src/api/returns";
import { ClaimRejectedPanel } from "../../../src/returns/ClaimRejectedPanel";
import { ReturnAddressCard } from "../../../src/returns/ReturnAddressCard";
import { exchangeShipmentOf } from "../../../src/returns/approvedTerms";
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
      <ReturnAddressCard item={r} />
      <GlassCard>
        <Txt variant="caption" dim>{t("returns.detail.reason")}</Txt>
        <Txt>{t(`returns.reason.${r.reasonCode}`)} · {t("returns.qty")} {r.qty}</Txt>
        <Txt variant="caption" dim>{t("returns.detail.requested")}: {r.requestedAt.slice(0, 10)}</Txt>
      </GlassCard>
      <GlassCard>
        <Txt variant="caption" dim>{t(exchangeShipmentOf(r) ? "claim.exchangeShipped.title" : "returns.detail.pickup")}</Txt>
        <Txt>
          {r.pickupCarrier && r.pickupTrackingNo
            ? t("order.tracking", { carrier: r.pickupCarrier, trackingNo: r.pickupTrackingNo })
            : t("returns.detail.pickupNone")}
        </Txt>
      </GlassCard>
      {r.refundAmountKrw !== null ? (
        <GlassCard strong>
          <Txt>{t("returns.detail.refund")}: {formatKrw(r.refundAmountKrw)}</Txt>
        </GlassCard>
      ) : null}
    </Screen>
  );
}
