import { Button, color, Failed, GlassCard, Loading, Screen, space, Txt } from "@kovil/ui";
import { router, useLocalSearchParams } from "expo-router";
import { useCallback } from "react";
import { StyleSheet, useWindowDimensions, View } from "react-native";
import { getMyProduct, type SellerProductListItem } from "../../../api/catalog";
import { useT } from "../../../i18n";
import { useSession } from "../../../session/SessionProvider";
import { useAsyncData } from "../../money/useAsyncData";

/** Two columns from this width up (PC), one stacked column below it (phone browser). */
const WIDE_BREAKPOINT = 900;

/** s-deleted: admin takedown reason and note, with the fix-and-re-register path. */
export default function SellerDeletedProductScreen() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const { t } = useT();
  const { token } = useSession();
  const { width } = useWindowDimensions();
  const fetcher = useCallback((tok: string) => getMyProduct(id, tok), [id]);
  const { state, reload } = useAsyncData(fetcher, token);
  return (
    <Screen>
      <Txt variant="title">{t("sellerDeleted.title")}</Txt>
      {state.status === "loading" ? <Loading /> : null}
      {state.status === "error" ? <Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={reload} /> : null}
      {state.status === "ready" ? <DeletedDetail product={state.data} wide={width >= WIDE_BREAKPOINT} /> : null}
    </Screen>
  );
}

function DeletedDetail({ product, wide }: { product: SellerProductListItem; wide: boolean }) {
  const { t } = useT();
  if (product.status !== "TAKEN_DOWN") return <Txt dim>{t("sellerDeleted.notDeleted")}</Txt>;
  const day = product.updatedAt ? new Date(product.updatedAt).toLocaleDateString() : "";
  const reason = product.takedownReason ?? "OTHER";
  return (
    <View style={wide ? styles.wide : styles.narrow}>
      <GlassCard strong style={styles.column}>
        <Txt tone={color.danger}>{product.title}</Txt>
        <Txt variant="caption" dim>{t("sellerDeleted.removedOn", { date: day })}</Txt>
        <Txt variant="caption" dim>{t("sellerDeleted.reasonLabel")}</Txt>
        <Txt>{t(`sellerDeleted.reasons.${reason}`)}</Txt>
        <Txt variant="caption" dim>{t("sellerDeleted.memoLabel")}</Txt>
        <Txt>{product.reviewNote || t("sellerDeleted.noMemo")}</Txt>
      </GlassCard>
      <GlassCard style={styles.column}>
        <Txt variant="caption" dim>{t("sellerDeleted.ordersNote")}</Txt>
        <Button
          label={t("sellerDeleted.reregister")}
          onPress={() => router.push(`/(seller)/products/wizard?id=${encodeURIComponent(product.id)}`)}
        />
      </GlassCard>
    </View>
  );
}

const styles = StyleSheet.create({
  wide: { flexDirection: "row", gap: space.sm, alignItems: "flex-start" },
  narrow: { flexDirection: "column", gap: space.sm },
  column: { flex: 1, width: "100%" },
});
