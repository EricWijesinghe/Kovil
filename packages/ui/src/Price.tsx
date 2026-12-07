import { StyleSheet, View, type StyleProp, type ViewStyle } from "react-native";
import { formatKrw } from "./format";
import { Txt } from "./Txt";
import { color, space } from "./tokens";

/** Saffron KRW price (ADR-030 price token). Optional struck-through compare-at price. */
export function Price({ krw, compareAtKrw, style, size = "price" }: {
  krw: number; compareAtKrw?: number | undefined; style?: StyleProp<ViewStyle>; size?: "price" | "display";
}) {
  return (
    <View style={[styles.row, style]} accessibilityLabel={formatKrw(krw)}>
      <Txt variant={size} tone={color.saffron}>{formatKrw(krw)}</Txt>
      {compareAtKrw && compareAtKrw > krw ? (
        <Txt variant="caption" faint style={styles.strike}>{formatKrw(compareAtKrw)}</Txt>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", alignItems: "baseline", gap: space.sm, flexWrap: "wrap" },
  strike: { textDecorationLine: "line-through" },
});
