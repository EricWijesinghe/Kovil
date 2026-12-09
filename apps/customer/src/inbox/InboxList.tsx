import { Icon, Press, Txt, color } from "@kovil/ui";
import { Image } from "expo-image";
import { StyleSheet, View } from "react-native";
import { useT } from "../i18n";
import { KIND_ICON, type InboxItem } from "./inboxModel";

/** One inbox row: type icon, one line, body. Unread state is a dot plus a label, never colour alone. */
export function InboxRow({ item, onOpen }: { item: InboxItem; onOpen: (item: InboxItem) => void }) {
  const { t } = useT();
  const state = item.read ? t("inbox.read") : t("inbox.unread");
  const isDeal = item.kind === "DEAL";
  return (
    <Press
      onPress={() => onOpen(item)}
      accessibilityRole="button"
      accessibilityLabel={`${item.title}. ${state}`}
      style={styles.row}
    >
      <View style={[styles.dot, item.read && styles.dotRead]} />
      {item.imageUrl ? (
        <Image source={item.imageUrl} style={styles.thumb} contentFit="cover" accessible={false} />
      ) : (
        <Icon name={KIND_ICON[item.kind]} size={20} color={isDeal ? color.savings.text : color.text} />
      )}
      <View style={styles.grow}>
        {item.discountPercent ? (
          <Txt variant="caption" tone={color.savings.text}>
            {t("inbox.discountRate", { pct: item.discountPercent })}
          </Txt>
        ) : null}
        <Txt variant="bodyLg" dim={item.read}>
          {item.title}
        </Txt>
        {item.body ? (
          <Txt variant="caption" dim={!isDeal} tone={isDeal ? color.savings.text : undefined}>
            {item.body}
          </Txt>
        ) : null}
      </View>
    </Press>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", alignItems: "flex-start", gap: 12, minHeight: 44, paddingVertical: 10 },
  grow: { flex: 1, gap: 2 },
  dot: { width: 8, height: 8, borderRadius: 4, marginTop: 8, backgroundColor: color.warning.bg },
  dotRead: { backgroundColor: "transparent" },
  thumb: { width: 44, height: 44, borderRadius: 8 },
});
