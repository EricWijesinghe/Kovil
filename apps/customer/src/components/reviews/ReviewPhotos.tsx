import { Ionicons } from "@expo/vector-icons";
import { Press, Txt, color, radius, space } from "@kovil/ui";
import { Image } from "expo-image";
import { ActivityIndicator, StyleSheet, View } from "react-native";
import { useT } from "../../i18n";

export interface DraftPhoto { id: string; uri: string }

const TILE = 76;

/** Photo row of the review form (c-review-write): thumbnails with remove, then a camera tile "n / max". */
export function ReviewPhotos({ photos, max, busy, onAdd, onRemove }: {
  photos: DraftPhoto[]; max: number; busy: boolean; onAdd: () => void; onRemove: (id: string) => void;
}) {
  const { t } = useT();
  return (
    <View style={styles.row}>
      {photos.map((p) => (
        <View key={p.id} style={styles.tile}>
          <Image source={p.uri} style={styles.img} contentFit="cover" accessibilityLabel={t("reviews.photo")} />
          <Press onPress={() => onRemove(p.id)} accessibilityRole="button" accessibilityLabel={t("reviewWrite.removePhoto")} style={styles.remove}>
            <Ionicons name="close" size={14} color={color.light.bg} />
          </Press>
        </View>
      ))}
      {photos.length < max ? (
        <Press onPress={onAdd} disabled={busy} accessibilityRole="button" accessibilityLabel={t("reviewWrite.addPhoto")} style={[styles.tile, styles.add]}>
          {busy ? <ActivityIndicator color={color.textDim} /> : <Ionicons name="camera-outline" size={24} color={color.textDim} />}
          <Txt variant="caption" dim>{t("reviewWrite.photoCount", { count: photos.length, max })}</Txt>
        </Press>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
  tile: { width: TILE, height: TILE, borderRadius: radius.sm, overflow: "hidden" },
  img: { width: "100%", height: "100%" },
  add: { borderWidth: 1, borderStyle: "dashed", borderColor: color.lineStrong, alignItems: "center", justifyContent: "center", gap: 2 },
  remove: { position: "absolute", top: 4, end: 4, width: 20, height: 20, borderRadius: 10, backgroundColor: color.scrim, alignItems: "center", justifyContent: "center" },
});
