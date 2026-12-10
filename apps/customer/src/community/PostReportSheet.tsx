import { Ionicons } from "@expo/vector-icons";
import { Button, GlassSheet, Press, Txt, color, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import { useT } from "../i18n";
import type { ReportReason } from "./communityApi";
import { REPORT_REASONS } from "./communityOptions";

/** Report one reason, optionally block the author in the same step (C-65). */
export function PostReportSheet({ visible, onClose, onSubmit }: {
  visible: boolean; onClose: () => void; onSubmit: (reason: ReportReason, block: boolean) => Promise<void>;
}) {
  const { t } = useT();
  const [reason, setReason] = useState<ReportReason | null>(null);
  const [block, setBlock] = useState(false);
  const [busy, setBusy] = useState(false);

  /** Clears the choices on every close so the next open starts blank. */
  const close = () => {
    setReason(null);
    setBlock(false);
    onClose();
  };

  const submit = async () => {
    if (!reason) return;
    setBusy(true);
    await onSubmit(reason, block);
    setBusy(false);
    close();
  };

  return (
    <GlassSheet visible={visible} onClose={close}>
      <Txt variant="title">{t("community.report.title")}</Txt>
      {REPORT_REASONS.map((r) => (
        <Press key={r} accessibilityRole="radio" accessibilityState={{ selected: reason === r }} accessibilityLabel={t(`community.report.reasons.${r}`)} onPress={() => setReason(r)}>
          <View style={{ flexDirection: "row", alignItems: "center", gap: space.sm }}>
            <Ionicons name={reason === r ? "radio-button-on" : "radio-button-off"} size={22} color={color.text} />
            <Txt>{t(`community.report.reasons.${r}`)}</Txt>
          </View>
        </Press>
      ))}
      <Press accessibilityRole="checkbox" accessibilityState={{ checked: block }} accessibilityLabel={t("community.report.blockAuthor")} onPress={() => setBlock(!block)}>
        <View style={{ flexDirection: "row", alignItems: "center", gap: space.sm }}>
          <Ionicons name={block ? "checkbox" : "square-outline"} size={22} color={color.text} />
          <Txt variant="caption" dim>{t("community.report.blockAuthor")}</Txt>
        </View>
      </Press>
      {reason ? null : <Txt variant="caption" dim>{t("community.report.needReason")}</Txt>}
      <View style={{ flexDirection: "row", gap: space.sm }}>
        <Button label={t("community.report.cancel")} kind="glass" onPress={close} />
        <Button label={t("community.report.submit")} disabled={!reason} busy={busy} onPress={() => void submit()} />
      </View>
    </GlassSheet>
  );
}
