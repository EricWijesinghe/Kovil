import { LinearGradient } from "expo-linear-gradient";
import { StyleSheet, View, type StyleProp, type ViewStyle } from "react-native";
import { Press } from "./Press";
import { Txt } from "./Txt";
import { gradient, radius, space } from "./tokens";

/** Gradient tile for banner slots, category and collection entries. Index picks a palette stop. */
export function GlassTile({ label, index = 0, onPress, style, width }: {
  label: string; index?: number; onPress?: (() => void) | undefined; style?: StyleProp<ViewStyle>; width?: number;
}) {
  const pair = gradient.tiles[index % gradient.tiles.length] ?? gradient.tiles[0];
  return (
    <Press onPress={onPress} accessibilityLabel={label} style={[width ? { width } : null, style]}>
      <LinearGradient colors={pair} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={styles.tile}>
        <View style={styles.sheen} pointerEvents="none" />
        <Txt variant="bodyLg" style={{ fontWeight: "700" }}>{label}</Txt>
      </LinearGradient>
    </Press>
  );
}

const styles = StyleSheet.create({
  tile: { borderRadius: radius.md, padding: space.lg, minHeight: 112, justifyContent: "flex-end", overflow: "hidden" },
  sheen: { position: "absolute", top: 0, right: 0, bottom: 0, left: 0, borderTopLeftRadius: radius.md, borderTopRightRadius: radius.md, backgroundColor: "rgba(255,255,255,0.08)", height: "50%" },
});
