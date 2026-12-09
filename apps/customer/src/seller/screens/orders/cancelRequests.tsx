import { Button, Empty, Failed, GlassCard, ListSkeleton, Screen, Txt, color } from "@kovil/ui";
import { useEffect, useState } from "react";
import { approveSellerCancelRequest, listSellerCancelRequests, rejectSellerCancelRequest } from "../../../api/commerce";
import type { SellerCancelRequest } from "../../../api/commerceTypes";
import { DEMO, USE_MOCK } from "../../../api/config";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { useSellerStrings } from "../../sellerStrings";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: SellerCancelRequest[] };

/** Buyer cancel requests waiting for a decision (screen s-cancel-req, S-24). */
export default function SellerCancelRequests() {
  const { t } = useT();
  const { token } = useSession();
  const strings = useSellerStrings();
  const [state, setState] = useState<State>({ status: "loading" });
  const [busy, setBusy] = useState(false);
  const [failed, setFailed] = useState(false);

  const load = () => {
    if (!token) return;
    if (USE_MOCK && !DEMO) {
      setState({ status: "ready", items: [] });
      return;
    }
    listSellerCancelRequests(token)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token]);

  const decide = (action: (token: string) => Promise<unknown>) => {
    if (!token) return;
    setBusy(true);
    setFailed(false);
    action(token)
      .then(load)
      .catch(() => setFailed(true))
      .finally(() => setBusy(false));
  };

  if (state.status === "loading" || !strings) return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  return (
    <Screen>
      <Txt variant="title">{t("sellerCancel.title")}</Txt>
      {state.items.length === 0 ? <Empty icon="orders" text={t("sellerCancel.empty")} /> : <Txt variant="caption">{t("sellerCancel.approveHelp")}</Txt>}
      {state.items.map((r) => (
        <GlassCard key={r.id}>
          <Txt>{t("sellerCancel.requested")} · {new Date(r.requestedAt).toLocaleString()}</Txt>
          <Button label={t("sellerCancel.approve")} busy={busy} onPress={() => decide((tk) => approveSellerCancelRequest(tk, r.id))} />
          <Button label={t("sellerCancel.reject")} kind="glass" busy={busy} onPress={() => decide((tk) => rejectSellerCancelRequest(tk, r.id))} />
        </GlassCard>
      ))}
      {failed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("order.errorGeneric")}</Txt> : null}
    </Screen>
  );
}
