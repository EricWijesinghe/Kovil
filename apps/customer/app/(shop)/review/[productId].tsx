import { Ionicons } from "@expo/vector-icons";
import { Button, Failed, Glass, GlassCard, Loading, Press, Screen, Txt, color, radius, space } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { createProductReview, deleteMyReview, findMyReview, updateMyReview } from "../../../src/api/reviews";
import type { ReviewView } from "../../../src/api/reviewTypes";
import { ReviewForm } from "../../../src/components/reviews/ReviewForm";
import { useT } from "../../../src/i18n";
import { useSession } from "../../../src/session/SessionProvider";
import { initialDraft, toReviewRequest, type ReviewDraft } from "../../../src/reviews/draft";
import { OOTD_POINTS, REVIEW_MIN_CHARS, reviewPointsFor } from "../../../src/reviews/points";
import { reviewErrorKey } from "../../../src/reviews/errors";

type State = { status: "loading" } | { status: "error" } | { status: "ready"; existing: ReviewView | undefined };

/** Write a review after delivery, or edit mine (the server decides eligibility: 403 when not a verified buyer). */
export default function WriteReviewScreen() {
  const { t } = useT();
  const { productId = "" } = useLocalSearchParams<{ productId: string }>();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });
  /** Points the new review is expected to earn; null until a review is posted. */
  const [earned, setEarned] = useState<number | null>(null);

  const load = () => {
    if (!token) return router.replace("/sign-in");
    setState({ status: "loading" });
    findMyReview(token, productId)
      .then((existing) => setState({ status: "ready", existing }))
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token, productId]);

  if (state.status === "loading") return <Screen><Loading /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("reviews.loadError")} retryLabel={t("reviews.retry")} onRetry={load} /></Screen>;
  const { existing } = state;

  if (earned !== null) {
    return (
      <Screen>
        <Txt variant="title">{t("reviews.done.title")}</Txt>
        <GlassCard strong>
          <Txt>{earned > 0 ? t("reviews.done.points", { points: earned }) : t("reviews.done.noPoints", { min: REVIEW_MIN_CHARS })}</Txt>
          <Txt variant="caption" dim>{t("reviews.done.ootd", { points: OOTD_POINTS })}</Txt>
        </GlassCard>
        <Button label={t("reviews.done.writeOotd")} kind="primary" onPress={() => router.replace("/community/write")} />
        <Button label={t("reviews.done.close")} kind="glass" onPress={() => router.back()} />
      </Screen>
    );
  }

  const save = async (d: ReviewDraft): Promise<string | null> => {
    const req = toReviewRequest(d);
    if (!req.ok) return req.errorKey;
    if (!token) return "reviews.err.generic";
    try {
      if (existing) {
        await updateMyReview(token, existing.id, req.value);
        router.back();
      } else {
        await createProductReview(token, productId, req.value);
        setEarned(reviewPointsFor(req.value.body ?? "", false));
      }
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
        <ReviewForm initial={initialDraft(existing)} editing={existing !== undefined} onSubmit={save} onDelete={remove} />
      </View>
    </Screen>
  );
}

const styles = StyleSheet.create({
  round: { width: 44, height: 44, alignItems: "center", justifyContent: "center" },
});
