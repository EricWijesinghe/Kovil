import { Button, Failed, Loading, Txt, space } from "@kovil/ui";
import { router } from "expo-router";
import { useState } from "react";
import { View } from "react-native";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import { useProductReviews } from "../../reviews/useProductReviews";
import { ReportSheet } from "./ReportSheet";
import { ReviewCard } from "./ReviewCard";
import { ReviewSummaryCard } from "./ReviewSummaryCard";
import { signInHref } from "../../auth/signInHref";

/** Product page reviews: summary, paged list, helpful vote, report, and a write entry for signed-in users. */
export function ReviewsSection({ productId }: { productId: string }) {
  const { t, locale } = useT();
  const { token } = useSession();
  const rv = useProductReviews(productId, locale);
  const [reportId, setReportId] = useState<string | null>(null);

  const vote = async (reviewId: string) => {
    if (!token) return router.push(signInHref(`/(shop)/product/${productId}`));
    try {
      await rv.toggleHelpful(token, reviewId);
    } catch {
      // shortcut: no inline error for a failed vote; the count stays unchanged, the user can retry.
    }
  };

  return (
    <View style={{ gap: space.md }}>
      <Txt variant="title">{t("reviews.title")}</Txt>
      {rv.loading ? <Loading /> : null}
      {!rv.loading && rv.error && rv.items.length === 0 ? (
        <Failed text={t("reviews.loadError")} retryLabel={t("reviews.retry")} onRetry={rv.reload} />
      ) : null}
      {rv.summary ? <ReviewSummaryCard summary={rv.summary} /> : null}
      {rv.items.map((r) => (
        <ReviewCard key={r.id} review={r} helpful={rv.voted.has(r.id)}
          onHelpful={() => void vote(r.id)} onReport={() => (token ? setReportId(r.id) : router.push(signInHref(`/(shop)/product/${productId}`)))} />
      ))}
      {rv.hasMore ? <Button kind="glass" label={t("reviews.more")} onPress={rv.loadMore} /> : null}
      {token ? <Button kind="glass" icon="create" label={t("reviews.write")} onPress={() => router.push(`/review/${productId}`)} /> : null}
      {reportId && token ? (
        <ReportSheet visible reviewId={reportId} token={token} onClose={() => setReportId(null)} />
      ) : null}
    </View>
  );
}
