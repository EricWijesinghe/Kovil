import { Failed, Loading, Screen, Txt, color, radius, space } from "@kovil/ui";
import { Image } from "expo-image";
import { router, useLocalSearchParams } from "expo-router";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { getProduct } from "../../../src/api/catalog";
import { createProductReview, deleteMyReview, findMyReview, getMyReviewEligibility, updateMyReview, type ReviewEligibility } from "../../../src/api/reviews";
import type { ReviewView } from "../../../src/api/reviewTypes";
import type { Product } from "../../../src/api/types";
import { signInHref } from "../../../src/auth/signInHref";
import { InnerHeader } from "../../../src/components/InnerHeader";
import { AppealForm } from "../../../src/components/reviews/AppealForm";
import { ReviewForm, type PointsPreview } from "../../../src/components/reviews/ReviewForm";
import { useT } from "../../../src/i18n";
import { DEFAULT_REVIEW_POINTS_RULE } from "../../../src/points/reviewPointsRule";
import { initialDraft, toReviewRequest, type ReviewDraft } from "../../../src/reviews/draft";
import { reviewErrorKey } from "../../../src/reviews/errors";
import { useSession } from "../../../src/session/SessionProvider";

interface Ready { status: "ready"; existing: ReviewView | undefined; eligibility: ReviewEligibility | undefined; product: Product | undefined }
type State = { status: "loading" } | { status: "error" } | Ready;

function preview(e: ReviewEligibility | undefined): PointsPreview | null {
  if (!e?.eligible || e.textPoints == null || e.photoPoints == null) return null;
  return { textPoints: e.textPoints, photoPoints: e.photoPoints };
}

/** c-review-write: write a review after delivery, or edit mine (the server decides eligibility: 403 when not a verified buyer). */
export default function WriteReviewScreen() {
  const { t, locale } = useT();
  const { productId = "" } = useLocalSearchParams<{ productId: string }>();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });

  const load = () => {
    if (!token) return router.replace(signInHref(`/(shop)/review/${productId}`));
    setState({ status: "loading" });
    Promise.all([findMyReview(token, productId), getProduct(productId, locale).catch(() => undefined)])
      .then(async ([existing, product]) => {
        const eligibility = existing ? undefined : await getMyReviewEligibility(token, productId);
        setState({ status: "ready", existing, eligibility, product });
      })
      .catch(() => setState({ status: "error" }));
  };
  useEffect(load, [token, productId, locale]);

  const header = (
    <InnerHeader close title={state.status === "ready" && state.existing ? t("reviews.editTitle") : t("reviewWrite.title")}
      onBack={() => router.back()} backLabel={t("shop.back")} />
  );
  if (state.status === "loading") return <Screen>{header}<Loading /></Screen>;
  if (state.status === "error" || !token) return <Screen>{header}<Failed text={t("reviews.loadError")} retryLabel={t("reviews.retry")} onRetry={load} /></Screen>;
  const { existing, eligibility, product } = state;
  const minChars = eligibility?.minChars ?? DEFAULT_REVIEW_POINTS_RULE.minChars;

  const save = async (d: ReviewDraft, earned: number): Promise<string | null> => {
    const req = toReviewRequest(d, minChars);
    if (!req.ok) return req.errorKey;
    try {
      if (existing) {
        await updateMyReview(token, existing.id, req.value);
        router.back();
      } else {
        await createProductReview(token, productId, req.value);
        const photo = (req.value.mediaIds?.length ?? 0) > 0 ? "1" : "0";
        router.replace({ pathname: "/(shop)/review/done", params: { productId, points: String(earned), photo } });
      }
      return null;
    } catch (e) {
      return reviewErrorKey(e);
    }
  };

  const remove = async (): Promise<string | null> => {
    if (!existing) return "reviews.err.generic";
    try {
      await deleteMyReview(token, existing.id);
      router.back();
      return null;
    } catch (e) {
      return reviewErrorKey(e);
    }
  };

  const initialPhotos = (existing?.photos ?? []).flatMap((p) => (p.thumbnailUrl ?? p.mediumUrl ? [{ id: p.id, uri: (p.thumbnailUrl ?? p.mediumUrl) as string }] : []));
  const notEligible = !existing && eligibility !== undefined && !eligibility.eligible;

  return (
    <Screen>
      {header}
      {product ? (
        <View style={styles.item}>
          {product.images[0] ? <Image source={product.images[0]} style={styles.thumb} contentFit="cover" accessibilityIgnoresInvertColors /> : null}
          <Txt variant="body" numberOfLines={2} style={{ flex: 1 }}>{product.title}</Txt>
        </View>
      ) : null}
      {existing?.status === "HIDDEN" ? <AppealForm token={token} reviewId={existing.id} /> : null}
      {notEligible ? (
        <Txt variant="body" dim>{t("reviews.err.notEligible")}</Txt>
      ) : (
        <ReviewForm token={token} initial={{ ...initialDraft(existing), mediaIds: initialPhotos.map((p) => p.id) }} initialPhotos={initialPhotos}
          editing={existing !== undefined} minChars={minChars} points={preview(eligibility)} onSubmit={save} onDelete={remove} />
      )}
    </Screen>
  );
}

const styles = StyleSheet.create({
  item: { flexDirection: "row", alignItems: "center", gap: space.md, paddingVertical: space.sm, borderBottomWidth: 1, borderBottomColor: color.line },
  thumb: { width: 56, height: 70, borderRadius: radius.sm },
});
