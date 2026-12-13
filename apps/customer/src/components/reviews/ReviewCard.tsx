import { Chip, GlassCard, Press, Txt, color, space } from "@kovil/ui";
import { Image } from "expo-image";
import { View } from "react-native";
import type { ReviewView } from "../../api/reviewTypes";
import { useT } from "../../i18n";
import { reviewInfoLines } from "../../reviews/reviewInfo";
import { RatingStars } from "./RatingStars";

/** One published review: stars, fit answer, opt-in body metrics, text, photos, seller reply, helpful vote, report. */
export function ReviewCard({ review, helpful, onHelpful, onReport }: {
  review: ReviewView; helpful: boolean; onHelpful: () => void; onReport: () => void;
}) {
  const { t, locale } = useT();
  return (
    <GlassCard>
      <RatingStars rating={review.rating} />
      {review.fit ? <Txt variant="caption" dim>{t("reviews.fitTitle")}: {t(`reviews.fit.${review.fit}`)}</Txt> : null}
      {reviewInfoLines(review, t).map((line) => <Txt key={line} variant="caption" faint>{line}</Txt>)}
      {review.pointsRewarded ? <Txt variant="caption" tone={color.success}>{t("reviews.pointsRewarded")}</Txt> : null}
      {review.title ? <Txt variant="bodyLg">{review.title}</Txt> : null}
      <Txt variant="body">{review.body}</Txt>
      {/* shortcut: mediaKeys are used directly as image URIs; no media URL contract yet. */}
      {review.mediaKeys.map((key) => (
        <Image key={key} source={key} style={{ width: 96, height: 96, borderRadius: 12 }} contentFit="cover" accessibilityLabel={t("reviews.photo")} />
      ))}
      {(review.photos ?? []).length > 0 ? (
        <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
          {(review.photos ?? []).map((p) => (
            <Image key={p.id} source={p.mediumUrl ?? p.thumbnailUrl ?? null} style={{ width: 96, height: 96, borderRadius: 12 }} contentFit="cover" accessibilityLabel={t("reviews.photo")} />
          ))}
        </View>
      ) : null}
      {review.sellerReply ? (
        <GlassCard>
          <Txt variant="caption" dim>{t("reviews.sellerReply")}</Txt>
          <Txt variant="body">{review.sellerReply}</Txt>
        </GlassCard>
      ) : null}
      <View style={{ flexDirection: "row", alignItems: "center", justifyContent: "space-between", gap: space.md }}>
        <Chip label={t("reviews.helpful", { count: review.helpfulCount })} icon="thumbs-up" selected={helpful} onPress={onHelpful} />
        <Txt variant="caption" faint>{new Date(review.createdAt).toLocaleDateString(locale)}</Txt>
        <Press onPress={onReport} accessibilityRole="button" accessibilityLabel={t("reviews.report")}>
          <Txt variant="caption" dim>{t("reviews.report")}</Txt>
        </Press>
      </View>
    </GlassCard>
  );
}
