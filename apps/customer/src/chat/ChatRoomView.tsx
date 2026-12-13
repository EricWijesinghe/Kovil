import { Press, Txt, color, formatKrw, space } from "@kovil/ui";
import { Image } from "expo-image";
import { StyleSheet, View } from "react-native";
import type { PickedFile } from "../api/mediaUpload";
import type { Product } from "../api/types";
import { useT } from "../i18n";

/**
 * Pinned banner after the seller missed the 24-business-hour reply (C-34, c-chat-delayed): Kovil support replies here
 * by `replyBy`.
 */
export function EscalationBanner({ replyBy }: { replyBy: Date | null }) {
  const { t, locale } = useT();
  const when = replyBy?.toLocaleString(locale, { month: "short", day: "numeric", hour: "numeric", minute: "2-digit" });
  return (
    <View style={styles.banner}>
      <Txt variant="caption" accessibilityRole="alert">{when ? t("chatx.replyBy", { time: when }) : t("buyerChat.escalated")}</Txt>
    </View>
  );
}

/** The product the inquiry is about, pinned above the messages (C-31). */
export function ProductPin({ product, onOpen }: { product: Product; onOpen: () => void }) {
  const { t } = useT();
  return (
    <Press onPress={onOpen} accessibilityRole="link" accessibilityLabel={t("chatx.pinnedA11y", { title: product.title })} style={styles.pin}>
      {product.images[0] ? <Image source={product.images[0]} style={styles.pinImg} contentFit="cover" /> : <View style={styles.pinImg} />}
      <View style={styles.pinText}>
        <Txt variant="body" numberOfLines={1}>{product.title}</Txt>
        <Txt variant="body" style={styles.bold}>{formatKrw(product.priceKrw)}</Txt>
      </View>
    </Press>
  );
}

/** Thumbnails of photos picked but not yet sent (C-33, at most five). */
export function PendingPhotos({ files }: { files: PickedFile[] }) {
  if (files.length === 0) return null;
  return (
    <View style={styles.strip}>
      {files.map((f) => (
        <View key={f.uri} style={styles.thumb}>
          <Image source={{ uri: f.uri }} style={styles.thumbImg} contentFit="cover" />
        </View>
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  banner: { padding: space.md, borderRadius: 12, backgroundColor: color.light.paper },
  pin: { flexDirection: "row", alignItems: "center", gap: space.md, padding: space.sm, borderRadius: 12, borderWidth: StyleSheet.hairlineWidth, borderColor: color.line },
  pinImg: { width: 48, height: 64, borderRadius: 6, backgroundColor: color.light.paper },
  pinText: { flex: 1, gap: 2 },
  bold: { fontWeight: "700" },
  strip: { flexDirection: "row", gap: space.sm },
  thumb: { width: 56, height: 56, borderRadius: 8, overflow: "hidden" },
  thumbImg: { width: "100%", height: "100%" },
});
