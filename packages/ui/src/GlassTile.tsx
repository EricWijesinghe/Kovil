import { StyleSheet, View, type StyleProp, type ViewStyle } from "react-native";
import { Press } from "./Press";
import { Txt } from "./Txt";
import { color, radius, space } from "./tokens";

/** Flat grey tile for category and collection entries. Tiles are content, so no gradient or glass (ADR-030 rev.6). */
export function GlassTile({ label, onPress, style, width }: {
  label: string; onPress?: (() => void) | undefined; style?: StyleProp<ViewStyle>; width?: number;
}) {
  return (
    <Press onPress={onPress} accessibilityLabel={label} style={[width ? { width } : null, style]}>
      <View style={styles.tile}>
        <Txt variant="bodyLg" style={{ fontWeight: "700" }}>{label}</Txt>
      </View>
    </Press>
  );
}

const styles = StyleSheet.create({
  tile: {
    borderRadius: radius.md,
    padding: space.lg,
    minHeight: 112,
    justifyContent: "flex-end",
    overflow: "hidden",
    backgroundColor: color.surface.calm.bg,
    borderWidth: 1,
    borderColor: color.surface.calm.border,
  },
});
