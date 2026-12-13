import { Ionicons } from "@expo/vector-icons";
import { Button, GlassSheet, Press, Txt, color, space } from "@kovil/ui";
import { Image } from "expo-image";
import { StyleSheet, View } from "react-native";
import type { PickedFile } from "../api/mediaUpload";
import { useT } from "../i18n";
import { MAX_CHAT_PHOTOS } from "./buyerChat";

/**
 * c-chat-photo: the picked photos as a grid (tap to remove), Album and Camera to add more, and Send (n).
 * Plain sheet: no blur or shadow.
 */
export function ChatPhotoSheet({ visible, files, busy, onAlbum, onCamera, onRemove, onSend, onClose }: {
  visible: boolean; files: readonly PickedFile[]; busy: boolean;
  onAlbum: () => void; onCamera: () => void; onRemove: (uri: string) => void; onSend: () => void; onClose: () => void;
}) {
  const { t } = useT();
  const full = files.length >= MAX_CHAT_PHOTOS;
  return (
    <GlassSheet visible={visible} onClose={onClose}>
      <View style={styles.wrap}>
        <Txt variant="bodyLg" style={styles.title}>{t("chatx.photo.title")}</Txt>
        <View style={styles.grid}>
          {files.map((f) => (
            <Press key={f.uri} onPress={() => onRemove(f.uri)} accessibilityRole="button" accessibilityLabel={t("chatx.photo.remove")} style={styles.cell}>
              <Image source={{ uri: f.uri }} style={styles.img} contentFit="cover" />
              <View style={styles.check}><Ionicons name="checkmark" size={14} color={color.light.bg} /></View>
            </Press>
          ))}
          <Press onPress={onAlbum} disabled={full} accessibilityRole="button" accessibilityLabel={t("chatx.photo.album")} style={[styles.cell, styles.add]}>
            <Ionicons name="images-outline" size={22} color={full ? color.textFaint : color.text} />
            <Txt variant="caption" dim>{t("chatx.photo.album")}</Txt>
          </Press>
          <Press onPress={onCamera} disabled={full} accessibilityRole="button" accessibilityLabel={t("chatx.photo.camera")} style={[styles.cell, styles.add]}>
            <Ionicons name="camera-outline" size={22} color={full ? color.textFaint : color.text} />
            <Txt variant="caption" dim>{t("chatx.photo.camera")}</Txt>
          </Press>
        </View>
        <Txt variant="caption" dim>{t("chatx.photo.limit", { count: files.length, max: MAX_CHAT_PHOTOS })}</Txt>
        <Button label={t("chatx.photo.send", { count: files.length })} busy={busy} disabled={files.length === 0} onPress={onSend} />
      </View>
    </GlassSheet>
  );
}

const CELL = 96;
const styles = StyleSheet.create({
  wrap: { gap: space.md },
  title: { fontWeight: "700", textAlign: "center" },
  grid: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
  cell: { width: CELL, height: CELL, borderRadius: 8, overflow: "hidden" },
  img: { width: "100%", height: "100%" },
  check: { position: "absolute", top: 4, end: 4, width: 20, height: 20, borderRadius: 10, backgroundColor: color.text, alignItems: "center", justifyContent: "center" },
  add: { borderWidth: 1, borderColor: color.line, alignItems: "center", justifyContent: "center", gap: 4 },
});
