import { space } from "@kovil/ui";
import type { ReactNode } from "react";
import { StyleSheet, View } from "react-native";
import { useSafeAreaInsets } from "react-native-safe-area-context";

/** Bottom action row that clears the home indicator (larger of the safe-area inset and space.md). */
export function SellerBottomActions({ children }: { children: ReactNode }) {
  const insets = useSafeAreaInsets();
  return <View style={[styles.dock, { paddingBottom: Math.max(insets.bottom, space.md) }]}>{children}</View>;
}

const styles = StyleSheet.create({
  dock: { gap: space.sm, paddingTop: space.sm },
});
