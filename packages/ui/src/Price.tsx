import { StyleSheet, View, type StyleProp, type ViewStyle } from "react-native";
import { formatKrw } from "./format";
import { Txt } from "./Txt";
import { color, space } from "./tokens";

/** KRW price: saffron at full price, savings green when discounted (ADR-030 rev.2). Optional struck-through compare-at price. */
export function Price({ krw, compareAtKrw, style, size = "price" }: {
  krw: number; compareAtKrw?: number | undefined; style?: StyleProp<ViewStyle>; size?: "price" | "display";
}) {
  const onSale = compareAtKrw !== undefined && compareAtKrw > krw;
  return (
    <View style={[styles.row, style]} accessibilityLabel={formatKrw(krw)}>
      <Txt variant={size} tone={onSale ? color.savings.text : color.saffron}>{formatKrw(krw)}</Txt>
      {onSale && compareAtKrw !== undefined ? (
        <Txt variant="caption" faint style={styles.strike}>{formatKrw(compareAtKrw)}</Txt>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", alignItems: "baseline", gap: space.sm, flexWrap: "wrap" },
  strike: { textDecorationLine: "line-through" },
});
