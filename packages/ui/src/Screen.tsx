import type { ReactNode } from "react";
import { StyleSheet, View, type StyleProp, type ViewStyle } from "react-native";
import Animated from "react-native-reanimated";
import { SafeAreaView, useSafeAreaInsets } from "react-native-safe-area-context";
import { AquaBackdrop } from "./AquaBackdrop";
import type { useScrollOffset } from "./LargeTitle";
import { color, space } from "./tokens";

/** Height of the floating tab bar plus its gap: the scroll content inset under the tab bar. */
export const CHROME_CLEARANCE = 120;

/** White background + safe area. scroll=false for screens that bring their own list. */
/** maxWidth keeps desktop web readable: content centres instead of stretching edge to edge. */
/** aurora: watery AquaBackdrop behind content so glass refracts colour (rev.4). calm: flat grouped surface, no aurora (checkout, ADR-030 rev.2). */
/** onScroll: from useScrollOffset(), drives the large-title collapse. */
/** bottomInset: px kept clear under a floating bar (tab bar, sticky buy bar), above the safe area. */
export function Screen({ children, scroll = true, style, edges = ["top"], maxWidth = 1100, calm = false, aurora = true, bottomInset = CHROME_CLEARANCE, onScroll }: {
  children: ReactNode; scroll?: boolean; style?: StyleProp<ViewStyle>; edges?: ("top" | "bottom")[]; maxWidth?: number; calm?: boolean; aurora?: boolean; bottomInset?: number;
  onScroll?: ReturnType<typeof useScrollOffset>["onScroll"];
}) {
  const insets = useSafeAreaInsets();
  return (
    <View style={[styles.root, { backgroundColor: calm ? color.surface.calm.bg : color.light.bg }]}>
      {aurora && !calm ? <AquaBackdrop /> : null}
      <SafeAreaView edges={edges} style={styles.root}>
        {scroll ? (
          <Animated.ScrollView onScroll={onScroll} scrollEventThrottle={16} contentContainerStyle={[styles.pad, { width: "100%", maxWidth, alignSelf: "center", paddingBottom: bottomInset + insets.bottom }, style]} keyboardShouldPersistTaps="handled" showsVerticalScrollIndicator={false}>
            {children}
          </Animated.ScrollView>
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
