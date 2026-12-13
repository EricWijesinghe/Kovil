import { Button, Field, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import { appealReview } from "../../api/reviews";
import { useT } from "../../i18n";

const APPEAL_MAX = 1000;

/** Shown on the author's own held review. One appeal; the server refuses a second or a closed hold. */
export function AppealForm({ token, reviewId }: { token: string; reviewId: string }) {
  const { t } = useT();
  const [body, setBody] = useState("");
  const [busy, setBusy] = useState(false);
  const [sent, setSent] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const submit = async () => {
    setBusy(true);
    setError(null);
    try {
      await appealReview(token, reviewId, { body: body.trim() });
      setSent(true);
    } catch {
      setError(t("reviews.appeal.unavailable"));
    } finally {
      setBusy(false);
    }
  };

  return (
    <View style={{ gap: space.sm }}>
      <Txt variant="caption" dim>{t("reviews.appeal.notice")}</Txt>
      {sent ? (
        <Txt variant="caption">{t("reviews.appeal.sent")}</Txt>
      ) : (
        <>
          <Field label={t("reviews.appeal.label")} value={body} maxLength={APPEAL_MAX} multiline onChangeText={setBody} />
          {error ? <Txt variant="caption" tone={color.danger}>{error}</Txt> : null}
          <Button label={t("reviews.appeal.submit")} busy={busy} disabled={busy || body.trim().length === 0} onPress={() => void submit()} />
        </>
      )}
    </View>
  );
}
