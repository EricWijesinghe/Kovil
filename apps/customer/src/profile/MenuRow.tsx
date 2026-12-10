import { Ionicons } from "@expo/vector-icons";
import { color, Press, space, Txt } from "@kovil/ui";
import type { ComponentProps } from "react";
import { StyleSheet, View } from "react-native";

type IconName = ComponentProps<typeof Ionicons>["name"];

// Prototype v1.3 .li: 52px row, 16px gutters, hairline divider, label left, value and chevron right.
export function MenuRow({ icon, label, value, onPress }: {
  icon: IconName; label: string; value?: string | undefined; onPress: () => void;
}) {
  return (
    <Press onPress={onPress} accessibilityRole="button" accessibilityLabel={label} style={styles.row}>
      <Ionicons name={icon} size={22} color={color.text} />
      <View style={styles.label}>
        <Txt variant="body" tone={color.text}>{label}</Txt>
      </View>
      {value ? <Txt variant="caption" dim>{value}</Txt> : null}
      <Ionicons name="chevron-forward" size={16} color={color.textFaint} />
    </Press>
  );
}

const styles = StyleSheet.create({
  row: {
    flexDirection: "row",
    alignItems: "center",
    gap: space.md,
    minHeight: 52,
    paddingHorizontal: space.lg,
    borderBottomWidth: StyleSheet.hairlineWidth,
    borderBottomColor: color.line,
  },
  label: { flex: 1 },
});
