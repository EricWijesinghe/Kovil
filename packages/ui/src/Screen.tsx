import type { ReactNode } from "react";
import { ScrollView, StyleSheet, View, type StyleProp, type ViewStyle } from "react-native";
import { SafeAreaView, useSafeAreaInsets } from "react-native-safe-area-context";
import { Aurora } from "./Aurora";
import { color, space } from "./tokens";

/** Height of the floating tab bar plus its gap: the scroll content inset under the tab bar. */
export const CHROME_CLEARANCE = 120;

/** White background + safe area. scroll=false for screens that bring their own list. */
/** maxWidth keeps desktop web readable: content centres instead of stretching edge to edge. */
/** calm: solid low-saturation surface, no aurora (checkout and payment, ADR-030 rev.2). */
/** bottomInset: px kept clear under a floating bar (tab bar, sticky buy bar), above the safe area. */
export function Screen({ children, scroll = true, style, edges = ["top"], maxWidth = 1100, calm = false, bottomInset = CHROME_CLEARANCE }: {
  children: ReactNode; scroll?: boolean; style?: StyleProp<ViewStyle>; edges?: ("top" | "bottom")[]; maxWidth?: number; calm?: boolean; bottomInset?: number;
}) {
  const insets = useSafeAreaInsets();
  return (
    <View style={[styles.root, { backgroundColor: calm ? color.surface.calm.bg : color.light.bg }]}>
      {calm ? null : <Aurora />}
      <SafeAreaView edges={edges} style={styles.root}>
        {scroll ? (
          <ScrollView contentContainerStyle={[styles.pad, { width: "100%", maxWidth, alignSelf: "center", paddingBottom: bottomInset + insets.bottom }, style]} keyboardShouldPersistTaps="handled" showsVerticalScrollIndicator={false}>
            {children}
          </ScrollView>
        ) : (
          <View style={[styles.root, style]}>{children}</View>
        )}
      </SafeAreaView>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, overflow: "hidden" },
  pad: { padding: space.lg, paddingBottom: 120, gap: space.lg },
});
