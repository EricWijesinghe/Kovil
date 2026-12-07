import { Empty, Failed, Loading, Screen, Txt } from "@kovil/ui";
import { useEffect, useState } from "react";
import { USE_MOCK } from "../../../src/api/config";
import type { ReviewView } from "../../../src/api/sellerOps";
import { useT } from "../../../src/i18n";
import { ReviewCard } from "../../../src/seller/ReviewCard";
import { listMyProductReviews } from "../../../src/seller/myReviews";
import { useSession } from "../../../src/session/SessionProvider";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: ReviewView[] };

/** Published reviews of my products; each can get a seller reply (FR-SEL reviews). */
export default function SellerReviewsScreen() {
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
    listMyProductReviews(token)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token]);

  if (state.status === "loading") return <Screen><Loading /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("order.errorGeneric")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  return (
    <Screen>
      <Txt variant="title">{t("sellerOps.reviews.title")}</Txt>
      {state.items.length === 0 ? <Empty text={t("sellerOps.reviews.empty")} /> : null}
      {state.items.map((r) => (
        <ReviewCard key={r.id} review={r} onChanged={load} />
      ))}
    </Screen>
  );
}
