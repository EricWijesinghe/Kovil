import { Ionicons } from "@expo/vector-icons";
import { Failed, Glass, Loading, Press, Screen, Txt, color, radius, space } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { createProductReview, deleteMyReview, findMyReview, updateMyReview } from "../../../src/api/reviews";
import type { ReviewView } from "../../../src/api/reviewTypes";
import { AppealForm } from "../../../src/components/reviews/AppealForm";
import { ReviewForm } from "../../../src/components/reviews/ReviewForm";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { initialDraft, toReviewRequest, type ReviewDraft } from "../../../src/reviews/draft";
import { reviewErrorKey } from "../../../src/reviews/errors";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; existing: ReviewView | undefined };

/** Write a review after delivery, or edit mine (the server decides eligibility: 403 when not a verified buyer). */
export default function WriteReviewScreen() {
  const { t } = useT();
  const { productId = "" } = useLocalSearchParams<{ productId: string }>();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });

  const [attempt, setAttempt] = useState(0);
  const load = () => {
    setState({ status: "loading" });
    setAttempt((n) => n + 1);
  };
  useEffect(() => {
    if (!token) {
      router.replace("/sign-in");
      return;
    }
    let live = true;
    findMyReview(token, productId)
      .then((existing) => live && setState({ status: "ready", existing }))
      .catch(() => live && setState({ status: "error" }));
    return () => {
      live = false;
    };
  }, [token, productId, attempt]);

  if (state.status === "loading") return <Screen><Loading /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("reviews.loadError")} retryLabel={t("reviews.retry")} onRetry={load} /></Screen>;
  const { existing } = state;

  const save = async (d: ReviewDraft): Promise<string | null> => {
    const req = toReviewRequest(d);
    if (!req.ok) return req.errorKey;
    if (!token) return "reviews.err.generic";
    try {
      if (existing) await updateMyReview(token, existing.id, req.value);
      else await createProductReview(token, productId, req.value);
      router.back();
      return null;
    } catch (e) {
      return reviewErrorKey(e);
    }
  };

  const remove = async (): Promise<string | null> => {
    if (!token || !existing) return "reviews.err.generic";
    try {
      await deleteMyReview(token, existing.id);
      router.back();
      return null;
    } catch (e) {
      return reviewErrorKey(e);
    }
  };

  return (
    <Screen>
      <Press onPress={() => router.back()} accessibilityLabel={t("shop.back")} style={{ alignSelf: "flex-start" }}>
        <Glass radius={radius.pill} strong style={styles.round}><Ionicons name="chevron-back" size={22} color={color.text} /></Glass>
      </Press>
      <Txt variant="title">{existing ? t("reviews.editTitle") : t("reviews.writeTitle")}</Txt>
      <View style={{ gap: space.md }}>
        {existing?.status === "HIDDEN" && token ? <AppealForm token={token} reviewId={existing.id} /> : null}
        <ReviewForm initial={initialDraft(existing)} editing={existing !== undefined} onSubmit={save} onDelete={remove} />
      </View>
    </Screen>
  );
}

const styles = StyleSheet.create({
  round: { width: 44, height: 44, alignItems: "center", justifyContent: "center" },
});
