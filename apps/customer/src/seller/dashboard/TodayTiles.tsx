import { GlassCard, Press, Txt, color, space } from "@kovil/ui";
import { router } from "expo-router";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { todayTiles, type TodayTile } from "./logic";
import type { SellerOrder } from "../../api/commerceTypes";

/** Seller home to-do counts (S-17). Tapping a tile opens the list that clears it. */
export function TodayTiles({
  orders,
  questions,
  lowStock,
}: {
  orders: SellerOrder[];
  questions: number;
  lowStock: number;
}) {
  const { t } = useT();
  const labels = {
    newOrders: t("sellerDash.today.newOrders"),
    invoiceMissing: t("sellerDash.today.invoiceMissing"),
    questions: t("sellerDash.today.questions"),
    lowStock: t("sellerDash.today.lowStock"),
  };
  return (
    <View style={styles.grid}>
      {todayTiles(orders, questions, lowStock).map((tile) => (
        <TodayTileCell key={tile.key} tile={tile} label={labels[tile.key]} />
      ))}
    </View>
  );
}

function TodayTileCell({ tile, label }: { tile: TodayTile; label: string }) {
  return (
    <Press
      accessibilityRole="button"
      accessibilityLabel={`${label} ${tile.count}`}
      onPress={() => router.push(tile.route)}
      style={styles.cell}
    >
      <GlassCard>
        <Txt variant="caption" dim>
          {label}
        </Txt>
        <Txt variant="title" tone={tile.actionable ? color.brand.text : undefined}>
          {String(tile.count)}
        </Txt>
      </GlassCard>
    </Press>
  );
}

const styles = StyleSheet.create({
  grid: { flexDirection: "row", flexWrap: "wrap", gap: space.md },
  cell: { width: "47%" },
});
