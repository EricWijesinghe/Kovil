import type { Locale } from "@/lib/locales";
import { t } from "@/lib/messages";
import type { ReviewSummary as Summary } from "@/lib/reviews";

export function ReviewSummary({ summary, locale }: { summary: Summary; locale: Locale }) {
  const { averageRating, count, fit } = summary;
  return (
    <section className="k-glass k-panel" aria-labelledby="reviews-title">
      <h2 id="reviews-title">{t(locale, "w.reviews.title")}</h2>
      {averageRating === null ? (
        <p>{t(locale, "w.reviews.none")}</p>
      ) : (
        <p>
          {t(locale, "w.reviews.average", { rating: averageRating.toFixed(1), count })}
        </p>
      )}
      <dl>
        <dt>{t(locale, "w.reviews.fitSmall")}</dt>
        <dd>{fit.small}</dd>
        <dt>{t(locale, "w.reviews.fitTrueToSize")}</dt>
        <dd>{fit.trueToSize}</dd>
        <dt>{t(locale, "w.reviews.fitLarge")}</dt>
        <dd>{fit.large}</dd>
      </dl>
    </section>
  );
}
