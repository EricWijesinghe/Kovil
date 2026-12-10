import { Button, Chip, Field, GlassCard, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import type { FitSize } from "../../api/reviewTypes";
import { useT } from "../../i18n";
import { BODY_MAX, TITLE_MAX, USUAL_SIZE_MAX, type ReviewDraft } from "../../reviews/draft";
import { RatingPicker } from "./RatingPicker";

const FITS: FitSize[] = ["SMALL", "TRUE_TO_SIZE", "LARGE"];

/** Write or edit form. onSubmit/onDelete return an error message key, or null on success (the screen navigates away). */
export function ReviewForm({ initial, editing, onSubmit, onDelete }: {
  initial: ReviewDraft; editing: boolean;
  onSubmit: (d: ReviewDraft) => Promise<string | null>; onDelete: () => Promise<string | null>;
}) {
  const { t } = useT();
  const [d, setD] = useState<ReviewDraft>(initial);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const patch = (p: Partial<ReviewDraft>) => setD((prev) => ({ ...prev, ...p }));
  const run = async (fn: () => Promise<string | null>) => {
    setBusy(true);
    setError(null);
    setError(await fn());
    setBusy(false);
  };

  return (
    <GlassCard>
      <Txt variant="caption" dim>{t("reviews.ratingLabel")}</Txt>
      <RatingPicker value={d.rating} onChange={(rating) => patch({ rating })} />
      <Txt variant="caption" dim>{t("reviews.fitQuestion")}</Txt>
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {FITS.map((f) => (
          <Chip key={f} label={t(`reviews.fit.${f}`)} selected={d.fit === f} onPress={() => patch({ fit: d.fit === f ? undefined : f })} />
        ))}
      </View>
      <Field label={t("reviews.titleLabel")} value={d.title} maxLength={TITLE_MAX} onChangeText={(title) => patch({ title })} />
      <Field label={t("reviews.bodyLabel")} value={d.body} maxLength={BODY_MAX} multiline onChangeText={(body) => patch({ body })} />
      <Chip label={t("reviews.bodyOptIn")} icon={d.bodyOptIn ? "checkbox" : "square-outline"} selected={d.bodyOptIn}
        onPress={() => patch({ bodyOptIn: !d.bodyOptIn })} />
      <Txt variant="caption" faint>{t("reviews.bodyOptInHelp")}</Txt>
      {d.bodyOptIn ? (
        <>
          <Field label={t("reviews.heightLabel")} keyboardType="number-pad" value={d.heightCm} onChangeText={(heightCm) => patch({ heightCm })} />
          <Field label={t("reviews.weightLabel")} keyboardType="number-pad" value={d.weightKg} onChangeText={(weightKg) => patch({ weightKg })} />
          <Field label={t("reviews.usualSizeLabel")} value={d.usualSize} maxLength={USUAL_SIZE_MAX} onChangeText={(usualSize) => patch({ usualSize })} />
        </>
      ) : null}
      {error ? <Txt variant="caption" tone={color.danger}>{t(error)}</Txt> : null}
      <Button label={t("reviews.submit")} icon="checkmark" busy={busy} disabled={busy} onPress={() => void run(() => onSubmit(d))} />
      {editing ? <Button kind="danger" label={t("reviews.delete")} disabled={busy} onPress={() => void run(onDelete)} /> : null}
    </GlassCard>
  );
}
