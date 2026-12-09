import { Empty, Failed, listEntering, Screen, Txt, ListSkeleton } from "@kovil/ui";
import { useEffect, useState } from "react";
import Animated, { useReducedMotion } from "react-native-reanimated";
import { listSellerReturns, type ReturnView } from "../../../api/sellerOps";
import { DEMO, USE_MOCK } from "../../../api/config";
import { useT } from "../../../i18n";
import { ReturnCard } from "../../ReturnCard";
import { useSession } from "../../../session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: ReturnView[] };

/** Return requests on my seller orders: approve/reject, then inspect received goods (FR-SEL returns). */
export default function SellerReturnsScreen() {
  const { t } = useT();
  const { token } = useSession();
  const reduced = useReducedMotion() ?? false;
  const [state, setState] = useState<State>({ status: "loading" });

  const load = () => {
    if (!token) return;
    if (USE_MOCK && !DEMO) {
      setState({ status: "ready", items: [] });
      return;
    }
    setState({ status: "loading" });
    listSellerReturns(token)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token]);

  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  return (
    <Screen>
      <Txt variant="title" accessibilityRole="header">{t("sellerOps.returns.title")}</Txt>
      {state.items.length === 0 ? <Empty text={t("sellerOps.returns.empty")} /> : null}
      {state.items.map((r, i) => (
        <Animated.View key={r.id} entering={listEntering(i, reduced)}>
          <ReturnCard row={r} onChanged={load} />
        </Animated.View>
      ))}
    </Screen>
  );
}
