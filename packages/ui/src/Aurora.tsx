import { LinearGradient } from "expo-linear-gradient";
import { StyleSheet } from "react-native";
import { color } from "./tokens";

/** Backdrop for every screen: a near-invisible white-to-grey gradient (ADR-030 rev.3). Kept under its old name. */
export function Aurora() {
  return <LinearGradient colors={color.aurora} start={{ x: 0, y: 0 }} end={{ x: 1, y: 1 }} style={StyleSheet.absoluteFill} pointerEvents="none" />;
}
