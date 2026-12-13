import { Failed, Loading, Press, Screen, Txt, color, space } from "@kovil/ui";
import { router, type Href } from "expo-router";
import { lazy, Suspense } from "react";
import { StyleSheet, View } from "react-native";
import { useT } from "../../i18n";
import { useSession } from "../../session/SessionProvider";
import { useAsyncData } from "../money/useAsyncData";
import { getDashboardSummary } from "./todayApi";
import { effectiveTone, openTaskCount, todayTiles, type TileTone, type TodayTile } from "./todayModel";

// Loaded with import() only (see SellerNavViews), so the nav labels never land in the shared web chunk.
const SellerMenu = lazy(() => import("../shell/SellerNavViews").then((m) => ({ default: m.SellerMenu })));

const TONE: Record<TileTone, string> = {
  default: color.ink,
  pink: color.brand.textLarge,
  amber: color.warning.text,
  red: color.danger,
};

/**
 * Seller mode home (prototype s-today-mobile): "오늘 할 일" with a 2-column grid of number cards that open the
 * matching list, then every seller section so a phone reaches all of the PC seller center's work.
 */
export default function TodayScreen() {
  const { t } = useT();
  const { token } = useSession();
  const { state, reload } = useAsyncData(getDashboardSummary, token);
  return (
    <Screen>
      <View style={styles.head}>
        <Txt variant="title" accessibilityRole="header">{t("sellerMode.today.title")}</Txt>
        {state.status === "ready" ? (
          <Txt variant="body" dim>{t("sellerMode.today.count", { count: openTaskCount(state.data) })}</Txt>
        ) : null}
      </View>
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? (
        <Failed text={t("sellerMode.today.loadFailed")} retryLabel={t("sellerMode.today.retry")} onRetry={reload} />
      ) : null}
      {state.status === "ready" ? (
        <View style={styles.grid} accessibilityLabel={t("sellerMode.today.cardsAria")}>
          {todayTiles(state.data).map((tile) => <Tile key={tile.key} tile={tile} label={t(`sellerMode.today.kpi.${tile.key}`)} />)}
        </View>
      ) : null}
      <Suspense fallback={null}>
        <SellerMenu />
      </Suspense>
    </Screen>
  );
}

/** Prototype `.kc`: white card, label above a large number; tone colours the number only. */
function Tile({ tile, label }: { readonly tile: TodayTile; readonly label: string }) {
  return (
    <Press
      onPress={() => router.push(tile.href as Href)}
      accessibilityRole="link"
      accessibilityLabel={`${label} ${tile.value}`}
      style={styles.tile}
    >
      <Txt variant="caption" dim>{label}</Txt>
      <Txt variant="headline" tone={TONE[effectiveTone(tile)]} style={styles.value}>{String(tile.value)}</Txt>
    </Press>
  );
}

const styles = StyleSheet.create({
  head: { flexDirection: "row", alignItems: "baseline", gap: space.sm },
  grid: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
  tile: {
    flexBasis: "47%",
    flexGrow: 1,
    paddingVertical: space.md,
    paddingHorizontal: space.lg,
    borderWidth: 1,
    borderColor: color.line,
    borderRadius: 12,
    backgroundColor: color.light.bg,
    gap: space.xs,
  },
  value: { fontWeight: "700", fontVariant: ["tabular-nums"] },
});
