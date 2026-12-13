import { Ionicons } from "@expo/vector-icons";
import { Press, Txt, color, space } from "@kovil/ui";
import type { ReactNode } from "react";
import { StyleSheet, View } from "react-native";

const SIDE = 44;

/** Inner-screen header per the design guide: plain white bar, back or close on the left, centred 17/700 title. No glass. */
export function InnerHeader({ title, onBack, backLabel, close = false, right }: {
  title: string; onBack: () => void; backLabel: string; close?: boolean; right?: ReactNode;
}) {
  return (
    <View style={styles.bar}>
      <Press onPress={onBack} accessibilityRole="button" accessibilityLabel={backLabel} style={styles.side}>
        <Ionicons name={close ? "close" : "chevron-back"} size={24} color={color.text} />
      </Press>
      <Txt accessibilityRole="header" numberOfLines={1} style={styles.title}>{title}</Txt>
      <View style={[styles.side, styles.trailing]}>{right}</View>
    </View>
  );
}

const styles = StyleSheet.create({
  bar: { flexDirection: "row", alignItems: "center", minHeight: SIDE, gap: space.sm },
  side: { width: SIDE, height: SIDE, alignItems: "flex-start", justifyContent: "center" },
  trailing: { alignItems: "flex-end" },
  title: { flex: 1, textAlign: "center", fontSize: 17, fontWeight: "700", color: color.text },
});
