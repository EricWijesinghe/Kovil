import { Empty, Failed, Loading, Press, Screen, Txt, color, space } from "@kovil/ui";
import { router } from "expo-router";
import { useCallback, useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import type { ProductSummary } from "../../../src/api/types";
import { ProductTile } from "../../../src/components/ProductTile";
import { useT } from "../../../src/i18n";
import { clearRecent, loadRecent } from "../../../src/recent/recentSync";
import { useSession } from "../../../src/session/SessionProvider";

const TILE_WIDTH = 160;
const openProduct = (p: ProductSummary) => router.push(`/(shop)/product/${p.id}`);

type State = { status: "loading" } | { status: "error" } | { status: "ready"; items: ProductSummary[] };

/** Full recently viewed list with clear. Guests see their local list; signed-in users the server list. */
export default function RecentScreen() {
  const { t, locale } = useT();
  const { token } = useSession();
  const [state, setState] = useState<State>({ status: "loading" });

  const load = useCallback(() => {
    setState({ status: "loading" });
    loadRecent(token, locale)
      .then((items) => setState({ status: "ready", items }))
      .catch(() => setState({ status: "error" }));
  }, [token, locale]);

  useEffect(() => {
    load();
  }, [load]);

  const clear = () => {
    clearRecent(token)
      .then(() => setState({ status: "ready", items: [] }))
      .catch(() => setState({ status: "error" }));
  };

  if (state.status === "loading") return <Screen><Loading /></Screen>;
  if (state.status === "error") return <Screen><Failed text={t("recent.loadError")} retryLabel={t("c.retry")} onRetry={load} /></Screen>;
  if (state.items.length === 0) return <Screen><Empty text={t("recent.empty")} /></Screen>;
  return (
    <Screen>
      <View style={styles.head}>
        <Txt variant="bodyLg" style={styles.title}>{t("recent.title")}</Txt>
        <Press onPress={clear} accessibilityRole="button" accessibilityLabel={t("recent.clearLabel")}>
          <Txt tone={color.danger}>{t("recent.clear")}</Txt>
        </Press>
      </View>
      <View style={styles.grid}>
        {state.items.map((p) => (
          <ProductTile key={p.id} p={p} width={TILE_WIDTH} onPress={() => openProduct(p)} />
        ))}
      </View>
    </Screen>
  );
}

const styles = StyleSheet.create({
  head: { flexDirection: "row", justifyContent: "space-between", alignItems: "center", paddingVertical: space.md },
  title: { fontWeight: "700" },
  grid: { flexDirection: "row", flexWrap: "wrap", gap: space.md },
});
