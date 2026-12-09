import { Glass, GlassCard, Txt, space } from "@kovil/ui";
import { Image } from "expo-image";
import { StyleSheet, View } from "react-native";
import type { PickedFile } from "../api/mediaUpload";
import { useT } from "../i18n";

/** Pinned banner: Kovil took over after the seller missed the 24-business-hour reply (C-34). */
export function EscalationBanner() {
  const { t } = useT();
  return (
    <GlassCard>
      <Txt variant="caption" accessibilityRole="alert">{t("buyerChat.escalated")}</Txt>
    </GlassCard>
  );
}

/** Thumbnails of photos picked but not yet sent (C-33, at most five). */
export function PendingPhotos({ files }: { files: PickedFile[] }) {
  if (files.length === 0) return null;
  return (
    <View style={styles.strip}>
      {files.map((f) => (
        <Glass key={f.uri} style={styles.thumb}>
          <Image source={{ uri: f.uri }} style={styles.thumbImg} contentFit="cover" />
        </Glass>
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  strip: { flexDirection: "row", gap: space.sm },
  thumb: { width: 56, height: 56, borderRadius: 8, overflow: "hidden" },
  thumbImg: { width: "100%", height: "100%" },
});
