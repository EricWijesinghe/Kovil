import { color, radius, space, Txt } from "@kovil/ui";
import { Pressable, StyleSheet, View } from "react-native";
import { groupDigits } from "../i18n/translate";
import { admin } from "./palette";

/** Prototype `.kc` card: label, big figure (pink or amber accent), small sub line. Opens its list when pressed. */
export function KpiCard({
  label,
  value,
  sub,
  tone = "plain",
  onPress,
  testID,
}: {
  label: string;
  value: number | string;
  sub?: string | undefined;
  tone?: "plain" | "pink" | "amber";
  onPress?: () => void;
  testID?: string;
}) {
  const figure = tone === "pink" ? admin.pinkFigure : tone === "amber" ? admin.amberFigure : color.text;
  const shown = typeof value === "number" ? groupDigits(value) : value;
  return (
    <Pressable
      testID={testID}
      accessibilityRole={onPress ? "button" : undefined}
      accessibilityLabel={`${label} ${shown}`}
      onPress={onPress}
      disabled={!onPress}
      style={({ pressed }) => [styles.card, pressed ? { borderColor: color.text } : null]}
    >
      <Txt variant="caption" dim>
        {label}
      </Txt>
      <Txt style={styles.figure} tone={figure}>
        {shown}
      </Txt>
      {sub ? (
        <Txt variant="caption" faint numberOfLines={2}>
          {sub}
        </Txt>
      ) : null}
    </Pressable>
  );
}

/** Small 14-day bar strip (prototype `.vbar sm`); heights relative to the window maximum. */
export function Spark({ values }: { values: number[] }) {
  const max = Math.max(1, ...values);
  return (
    <View style={styles.spark} accessibilityElementsHidden importantForAccessibility="no-hide-descendants">
      {values.map((v, i) => (
        <View key={i} style={[styles.bar, { height: `${Math.max(4, (v / max) * 100)}%` }]} />
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  card: {
    flexBasis: "47%",
    flexGrow: 1,
    backgroundColor: color.light.bg,
    borderWidth: 1,
    borderColor: color.line,
    borderRadius: radius.xl,
    padding: space.md,
    gap: 2,
  },
  figure: { fontSize: 28, lineHeight: 34, fontWeight: "800" },
  spark: { flexDirection: "row", alignItems: "flex-end", gap: 3, height: 48, marginTop: space.sm },
  bar: { flex: 1, backgroundColor: color.text, borderRadius: 2 },
});
