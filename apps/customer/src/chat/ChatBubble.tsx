import { Image } from "expo-image";
import { color, GlassCard, Press, space, Txt } from "@kovil/ui";
import { StyleSheet, View } from "react-native";
import type { ChatMessageView } from "../api/sellerChat";
import { useT } from "../i18n";

/** Speech bubble: own messages black on the right, the other party grey on the left (C-32). */
export function ChatBubble({ message, mine, showOriginal, onToggleOriginal }: {
  message: ChatMessageView; mine: boolean; showOriginal: boolean; onToggleOriginal: () => void;
}) {
  const { t } = useT();
  const translated = message.originalBody !== null;
  const admin = message.fromAdmin;
  return (
    <View style={[styles.row, mine ? styles.end : styles.start]}>
      <View style={[styles.bubble, mine ? styles.mine : styles.theirs]}>
        {admin ? (
          <View style={styles.adminLabel} accessibilityRole="text">
            <Txt variant="caption" style={styles.onMine}>{t("chat.room.adminLabel")}</Txt>
          </View>
        ) : null}
        {message.photos.map((p) => p.url ? (
          <Image key={p.mediaId} source={{ uri: p.url }} style={styles.photo} contentFit="cover" accessibilityLabel={t("buyerChat.photoAlt")} />
        ) : null)}
        {message.body ? <Txt style={mine ? styles.onMine : undefined}>{message.body}</Txt> : null}
        {translated ? (
          <Press onPress={onToggleOriginal} accessibilityRole="button" accessibilityLabel={showOriginal ? t("chat.room.hideOriginal") : t("chat.room.seeOriginal")}>
            <Txt variant="caption" dim>{showOriginal ? t("chat.room.hideOriginal") : `${t("chat.room.translated")} · ${t("chat.room.seeOriginal")}`}</Txt>
          </Press>
        ) : null}
        {translated && showOriginal ? (
          <GlassCard>
            <Txt variant="caption" dim>{t("chat.room.originalLabel")}</Txt>
            <Txt>{message.originalBody}</Txt>
          </GlassCard>
        ) : null}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row" },
  start: { justifyContent: "flex-start" },
  end: { justifyContent: "flex-end" },
  bubble: { maxWidth: "80%", borderRadius: 12, padding: space.sm, gap: space.xs },
  mine: { backgroundColor: color.action.bg },
  theirs: { backgroundColor: color.surface.calm.bg },
  onMine: { color: color.action.onBg },
  adminLabel: { alignSelf: "flex-start", backgroundColor: color.action.bg, borderRadius: 4, paddingHorizontal: space.xs, paddingVertical: 2 },
  photo: { width: 160, height: 160, borderRadius: 8 },
});
