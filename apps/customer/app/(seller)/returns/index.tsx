import { Empty, Failed, Loading, Screen, Txt } from "@kovil/ui";
import { useEffect, useState } from "react";
import { listSellerReturns, type ReturnView } from "../../../src/api/sellerOps";
import { USE_MOCK } from "../../../src/api/config";
import { useT } from "../../../src/i18n";
import { ReturnCard } from "../../../src/seller/ReturnCard";
import { useSession } from "../../../src/session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: ReturnView[] };

/** Return requests on my seller orders: approve/reject, then inspect received goods (FR-SEL returns). */
export default function SellerReturnsScreen() {
  const { t } = useT();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });

  const load = () => {
    if (!token) return;
    if (USE_MOCK) {
      setState({ status: "ready", items: [] });
      return;
    }
    setState({ status: "loading" });
    listSellerReturns(token)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token]);

  if (state.status === "loading") return <Screen><Loading /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  return (
    <Screen>
      <Txt variant="title">{t("sellerOps.returns.title")}</Txt>
      {state.items.length === 0 ? <Empty text={t("sellerOps.returns.empty")} /> : null}
      {state.items.map((r) => (
        <ReturnCard key={r.id} row={r} onChanged={load} />
      ))}
    </Screen>
  );
}
