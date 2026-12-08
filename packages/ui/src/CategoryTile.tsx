import { Image, StyleSheet, View } from "react-native";
import { Press } from "./Press";
import { Txt } from "./Txt";
import { color, space } from "./tokens";

/** Photo-circle category tile (prototype c-category). The selected ring marks the active category. */
export const CATEGORY_TILE_SIZE = 64;
const RING_WIDTH = 2;

export type CategoryTileProps = { label: string; imageUri?: string; selected?: boolean; onPress?: () => void };

export function CategoryTile({ label, imageUri, selected = false, onPress }: CategoryTileProps) {
  return (
    <Press onPress={onPress} accessibilityLabel={label} style={styles.tile}>
      <View style={[styles.circle, selected && styles.selected]}>
        {imageUri ? <Image source={{ uri: imageUri }} style={styles.image} accessible={false} /> : <View style={styles.placeholder} />}
      </View>
      <Txt variant="caption" style={[styles.label, selected && styles.labelOn]}>{label}</Txt>
    </Press>
  );
}

const styles = StyleSheet.create({
  tile: { alignItems: "center", gap: space.sm, width: CATEGORY_TILE_SIZE + space.lg },
  circle: {
    width: CATEGORY_TILE_SIZE,
    height: CATEGORY_TILE_SIZE,
    borderRadius: CATEGORY_TILE_SIZE / 2,
    overflow: "hidden",
    borderWidth: RING_WIDTH,
    borderColor: "transparent",
  },
  selected: { borderColor: color.brand.bg },
  image: { width: "100%", height: "100%" },
  placeholder: { flex: 1, backgroundColor: color.surface.calm.bg },
  label: { textAlign: "center" },
  labelOn: { fontWeight: "700" },
});
