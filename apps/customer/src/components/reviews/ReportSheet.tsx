import { Button, Chip, GlassSheet, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import { ApiError } from "../../api/client";
import { reportReview } from "../../api/reviews";
import type { ReportReason } from "../../api/reviewTypes";
import { useT } from "../../i18n";

const REASONS: ReportReason[] = ["SPAM", "ABUSE", "FAKE", "PERSONAL_INFO", "NOT_OWN_PHOTO", "OTHER"];

/** Abuse report for a published review. One report per reporter; 409 means already reported. */
export function ReportSheet({ visible, reviewId, token, onClose }: {
  visible: boolean; reviewId: string; token: string; onClose: () => void;
}) {
  const { t } = useT();
  const [reason, setReason] = useState<ReportReason | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const submit = async () => {
    if (!reason) return;
    setBusy(true);
    setError(null);
    try {
      await reportReview(token, reviewId, { reason });
      onClose();
    } catch (e) {
      const alreadyReported = e instanceof ApiError && e.status === 409;
      setError(t(alreadyReported ? "reviews.err.alreadyReported" : "reviews.err.generic"));
    } finally {
      setBusy(false);
    }
  };

  return (
    <GlassSheet visible={visible} onClose={onClose}>
      <Txt variant="title">{t("reviews.reportTitle")}</Txt>
      <View style={{ flexDirection: "row", flexWrap: "wrap", gap: space.sm }}>
        {REASONS.map((r) => (
          <Chip key={r} label={t(`reviews.reason.${r}`)} selected={reason === r} onPress={() => setReason(r)} />
        ))}
      </View>
      {error ? <Txt variant="caption" tone={color.danger}>{error}</Txt> : null}
      <Button label={t("reviews.reportSubmit")} onPress={() => void submit()} disabled={!reason} busy={busy} />
    </GlassSheet>
  );
}
