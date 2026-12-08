import { Empty, Failed, listEntering, Screen, Txt, ListSkeleton } from "@kovil/ui";
import { useEffect, useState } from "react";
import Animated, { useReducedMotion } from "react-native-reanimated";
import { USE_MOCK } from "../../../api/config";
import type { ReviewView } from "../../../api/sellerOps";
import { useT } from "../../../i18n";
import { ReviewCard } from "../../ReviewCard";
import { listMyProductReviews } from "../../myReviews";
import { useSession } from "../../../session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: ReviewView[] };

/** Published reviews of my products; each can get a seller reply (FR-SEL reviews). */
export default function SellerReviewsScreen() {
  const { t } = useT();
  const { token } = useSession();
  const reduced = useReducedMotion() ?? false;
  const [state, setState] = useState<State>({ status: "loading" });

  const load = () => {
    if (!token) return;
    if (USE_MOCK) {
      setState({ status: "ready", items: [] });
      return;
    }
    setState({ status: "loading" });
    listMyProductReviews(token)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token]);

  if (state.status === "loading") return <Screen><ListSkeleton /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  return (
    <Screen>
      <Txt variant="title">{t("sellerOps.reviews.title")}</Txt>
      {state.items.length === 0 ? <Empty text={t("sellerOps.reviews.empty")} /> : null}
      {state.items.map((r, i) => (
        <Animated.View key={r.id} entering={listEntering(i, reduced)}>
          <ReviewCard review={r} onChanged={load} />
        </Animated.View>
      ))}
    </Screen>
  );
}
