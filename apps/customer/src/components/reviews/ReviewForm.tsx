import { Button, Chip, Field, Txt, color, radius, space } from "@kovil/ui";
import { useState } from "react";
import { StyleSheet, TextInput, View } from "react-native";
import { uploadMediaAsset } from "../../api/mediaUpload";
import type { FitSize } from "../../api/reviewTypes";
import { PICK_PHOTOS, type PickPhotos } from "../../chat/photoPicker";
import { useT } from "../../i18n";
import { BODY_MAX, MAX_PHOTOS, USUAL_SIZE_MAX, type ReviewDraft } from "../../reviews/draft";
import { RatingPicker } from "./RatingPicker";
import { ReviewPhotos, type DraftPhoto } from "./ReviewPhotos";

const FITS: FitSize[] = ["SMALL", "TRUE_TO_SIZE", "LARGE"];

/** Points the review earns as typed: without and with a photo (server figures from review-eligibility). */
export interface PointsPreview { textPoints: number; photoPoints: number }

/**
 * Write or edit form (c-review-write): rating, fit, about you, body with a live 20-character counter,
 * up to five photos and the "Post review · +xP" button. onSubmit/onDelete return an error message key,
 * or null on success (the screen navigates away).
 */
export function ReviewForm({ token, initial, initialPhotos, editing, minChars, points, onSubmit, onDelete, pick = PICK_PHOTOS }: {
  token: string; initial: ReviewDraft; initialPhotos: DraftPhoto[]; editing: boolean; minChars: number;
  points: PointsPreview | null;
  onSubmit: (d: ReviewDraft, earned: number) => Promise<string | null>; onDelete: () => Promise<string | null>;
  pick?: PickPhotos;
}) {
  const { t } = useT();
  const [d, setD] = useState<ReviewDraft>(initial);
  const [photos, setPhotos] = useState<DraftPhoto[]>(initialPhotos);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [uploading, setUploading] = useState(false);
  const patch = (p: Partial<ReviewDraft>) => setD((prev) => ({ ...prev, ...p }));
  const length = d.body.trim().length;
  const earned = points ? (photos.length > 0 ? points.photoPoints : points.textPoints) : 0;
  const photoUnlocks = points !== null && photos.length === 0 && points.textPoints === 0 && points.photoPoints > 0;

  const addPhotos = async () => {
    setUploading(true);
    setError(null);
    try {
      const files = await pick(MAX_PHOTOS - photos.length);
      for (const file of files) {
        const id = await uploadMediaAsset(token, "REVIEW", file);
        setPhotos((prev) => [...prev, { id, uri: file.uri }]);
      }
    } catch {
      setError("reviewWrite.photoFailed");
    } finally {
      setUploading(false);
    }
  };

  const run = async (fn: () => Promise<string | null>) => {
    setBusy(true);
    setError(null);
    setError(await fn());
    setBusy(false);
  };

  const submit = () => {
    // Entering height or usual size under "About you" is the opt-in to show them with the review.
    const optIn = d.heightCm.trim() !== "" || d.usualSize.trim() !== "" || d.weightKg.trim() !== "";
    return onSubmit({ ...d, bodyOptIn: optIn, mediaIds: photos.map((p) => p.id) }, earned);
  };

  const label = editing ? t("reviewWrite.save") : earned > 0 ? t("reviewWrite.post", { points: earned.toLocaleString("en-US") }) : t("reviewWrite.postPlain");

  return (
    <View style={{ gap: space.md }}>
      <Txt variant="caption" tone={color.text} style={styles.label}>{t("reviewWrite.rating")}</Txt>
      <RatingPicker value={d.rating} onChange={(rating) => patch({ rating })} />
      <Txt variant="caption" tone={color.text} style={styles.label}>{t("reviews.fitQuestion")}</Txt>
      <View style={styles.row}>
        {FITS.map((f) => (
          <Chip key={f} label={t(`reviews.fit.${f}`)} selected={d.fit === f} onPress={() => patch({ fit: d.fit === f ? undefined : f })} />
        ))}
      </View>
      <Txt variant="caption" tone={color.text} style={styles.label}>{t("reviewWrite.aboutYou")}</Txt>
      <View style={styles.two}>
        <View style={styles.half}>
          <Field placeholder={t("reviewWrite.heightPlaceholder")} keyboardType="number-pad" value={d.heightCm} onChangeText={(heightCm) => patch({ heightCm })} />
        </View>
        <View style={styles.half}>
          <Field placeholder={t("reviewWrite.usualSizePlaceholder")} value={d.usualSize} maxLength={USUAL_SIZE_MAX} onChangeText={(usualSize) => patch({ usualSize })} />
        </View>
      </View>
      <Txt variant="caption" faint>{t("reviewWrite.aboutYouNote")}</Txt>
      <View style={styles.area}>
        <TextInput
          value={d.body}
          onChangeText={(body) => patch({ body })}
          multiline
          maxLength={BODY_MAX}
          placeholder={t("reviewWrite.bodyPlaceholder")}
          placeholderTextColor={color.textFaint}
          accessibilityLabel={t("reviews.bodyLabel")}
          style={styles.input}
        />
        <Txt variant="caption" tone={length >= minChars ? color.textDim : color.danger} accessibilityLiveRegion="polite">
          {length >= minChars ? t("reviewWrite.counterOk", { count: length }) : t("reviewWrite.counter", { count: length, min: minChars })}
        </Txt>
      </View>
      <ReviewPhotos photos={photos} max={MAX_PHOTOS} busy={uploading} onAdd={() => void addPhotos()}
        onRemove={(id) => setPhotos((prev) => prev.filter((p) => p.id !== id))} />
      {!editing && points ? (
        <View style={styles.points}>
          <Txt variant="body">{t("reviewWrite.points")}</Txt>
          <Txt variant="bodyLg">{t("reviewWrite.pointsValue", { points: earned.toLocaleString("en-US") })}</Txt>
        </View>
      ) : null}
      {photoUnlocks ? <Txt variant="caption" dim>{t("reviewWrite.photoNeeded")}</Txt> : null}
      {error ? <Txt variant="caption" tone={color.danger} accessibilityRole="alert">{t(error, { min: minChars })}</Txt> : null}
      <Button label={label} busy={busy} disabled={busy || uploading || length < minChars || d.rating < 1} onPress={() => void run(submit)} />
      {editing ? <Button kind="danger" label={t("reviews.delete")} disabled={busy} onPress={() => void run(onDelete)} /> : null}
    </View>
  );
}

const styles = StyleSheet.create({
  label: { fontSize: 13, fontWeight: "700" },
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
  two: { flexDirection: "row", gap: space.sm },
  half: { flex: 1 },
  area: { borderWidth: 1, borderColor: color.line, borderRadius: radius.sm, padding: space.md, gap: space.xs },
  input: { minHeight: 120, textAlignVertical: "top", fontSize: 15, color: color.text },
  points: { flexDirection: "row", justifyContent: "space-between", alignItems: "center", paddingVertical: space.sm, borderTopWidth: 1, borderTopColor: color.line },
});
