import { StyleSheet, View } from "react-native";
import { color } from "./tokens";

/** Backdrop for every screen: flat #F5F5F7 (ADR-030 rev.3, no gradients). Kept under its old name. */
export function Aurora() {
  return <View style={[StyleSheet.absoluteFill, { backgroundColor: color.aurora[3] }]} pointerEvents="none" />;
}
