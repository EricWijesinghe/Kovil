import { Button, Chip, Field, Txt, color, space } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import { useT } from "../i18n";
import { PHOTO_LIMIT, type ReturnDraft } from "./claimSteps";

/** Photo evidence for defect and wrong-item claims (C-56). Uploads run in the host; this step shows state and removal. */
export function PhotosStep({ draft, busy, error, onAdd, onRemove, onNote }: {
  draft: ReturnDraft; busy: boolean; error: string | null;
  onAdd: () => void; onRemove: (id: string) => void; onNote: (note: string) => void;
}) {
  const { t } = useT();
  const full = draft.photoIds.length >= PHOTO_LIMIT;
  return (
    <View style={styles.wrap}>
      <Txt variant="title">{t("returns.claim.photosTitle")}</Txt>
      <Txt tone={color.danger}>{t("returns.claim.photosRequired")}</Txt>
      <Txt variant="caption" dim>{t("returns.claim.photoCount", { n: draft.photoIds.length })}</Txt>
      <View style={styles.row}>
        {draft.photoIds.map((id, idx) => (
          <Chip key={id} label={`${t("returns.claim.photoRemove")} ${idx + 1}`} onPress={() => onRemove(id)} />
        ))}
      </View>
      {error ? <Txt variant="caption" tone={color.danger}>{error}</Txt> : null}
      <Button label={t("returns.claim.photoAdd")} kind="glass" busy={busy} disabled={full} onPress={onAdd} />
      <Field label={t("returns.claim.note")} value={draft.note} multiline maxLength={500} onChangeText={onNote} />
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { gap: space.sm },
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
});
