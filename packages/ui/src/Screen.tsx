import type { ReactNode } from "react";
import { ScrollView, StyleSheet, View, type StyleProp, type ViewStyle } from "react-native";
import { SafeAreaView, useSafeAreaInsets } from "react-native-safe-area-context";
import { Aurora } from "./Aurora";
import { space } from "./tokens";

/** Aurora background + safe area. scroll=false for screens that bring their own list. */
/** maxWidth keeps desktop web readable: content centres instead of stretching edge to edge. */
export function Screen({ children, scroll = true, style, edges = ["top"], maxWidth = 1100 }: {
  children: ReactNode; scroll?: boolean; style?: StyleProp<ViewStyle>; edges?: ("top" | "bottom")[]; maxWidth?: number;
}) {
  const insets = useSafeAreaInsets();
  return (
    <View style={styles.root}>
      <Aurora />
      <SafeAreaView edges={edges} style={styles.root}>
        {scroll ? (
          <ScrollView contentContainerStyle={[styles.pad, { width: "100%", maxWidth, alignSelf: "center", paddingBottom: 120 + insets.bottom }, style]} keyboardShouldPersistTaps="handled" showsVerticalScrollIndicator={false}>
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
