import { Badge, Button, Field, GlassCard, Txt, color } from "@kovil/ui";
import { useState } from "react";
import { replySellerReview, type ReviewView } from "../api/sellerOps";
import { useT } from "../i18n";
import { useSession } from "../session/SessionProvider";
import { canReply, validateReply } from "./reviews";
import { useSellerAction } from "./useSellerAction";

/** A published review with its seller reply; the reply form also edits an existing reply (PUT replaces it). */
export function ReviewCard({ review, onChanged }: { review: ReviewView; onChanged: () => void }) {
  const { t } = useT();
  const { token } = useSession();
  const { busy, failed, run } = useSellerAction(onChanged);
  const [body, setBody] = useState(review.sellerReply ?? "");
  const [error, setError] = useState<string | null>(null);

  const save = () => {
    const problem = validateReply(body);
    setError(problem);
    if (problem || !token) return;
    void run(() => replySellerReview(token, review.id, body.trim()));
  };

  return (
    <GlassCard>
      <Badge label={t("sellerOps.reviews.rating", { rating: review.rating })} />
      {review.title ? <Txt variant="bodyLg">{review.title}</Txt> : null}
      <Txt>{review.body}</Txt>
      {canReply(review) ? (
        <>
          <Field label={t("sellerOps.reviews.replyLabel")} value={body} multiline maxLength={1000}
            error={error ? t(error) : undefined} onChangeText={setBody} />
          <Button label={t(review.sellerReply ? "sellerOps.reviews.editReply" : "sellerOps.reviews.reply")} busy={busy} onPress={save} />
        </>
      ) : null}
      {failed ? <Txt variant="caption" accessibilityRole="alert" tone={color.danger}>{t("sellerOps.errors.actionFailed")}</Txt> : null}
    </GlassCard>
  );
}
