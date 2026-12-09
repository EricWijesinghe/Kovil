import { Button, formatKrw, Txt, color, space } from "@kovil/ui";
import { Modal, Pressable, StyleSheet, View } from "react-native";
import type { Product } from "../api/types";
import { VariantPicker } from "../components/VariantPicker";
import { useT } from "../i18n";
import { StockAlertButton } from "../likes/StockAlertButton";

/**
 * Option sheet opened by Buy now (P1-2). Sold-out options are struck and unselectable (VariantPicker).
 * Secondary Add to cart, primary Buy now. Sold out disables both.
 */
export function BuySheet({ visible, onClose, product, size, colorName, canBuy, token, onSize, onColor, onAddToCart, onBuyNow }: {
  visible: boolean; onClose: () => void; product: Product; size: string; colorName: string; canBuy: boolean;
  token: string | undefined; onSize: (s: string) => void; onColor: (c: string) => void;
  onAddToCart: () => void; onBuyNow: () => void;
}) {
  const { t } = useT();
  return (
    <Modal visible={visible} transparent animationType="slide" onRequestClose={onClose}>
      <Pressable style={styles.scrim} onPress={onClose} accessibilityRole="button" accessibilityLabel={t("shop.close")} />
      <View style={styles.sheet} accessibilityViewIsModal>
        <View style={styles.handle} />
        <View style={styles.body}>
          <Txt variant="title">{product.title}</Txt>
          <VariantPicker product={product} size={size} color={colorName} onSize={onSize} onColor={onColor} />
          <View style={styles.pick}>
            <Txt variant="caption" dim>{colorName} / {size}</Txt>
            <Txt variant="body">{formatKrw(product.priceKrw)}</Txt>
          </View>
          {canBuy ? null : <StockAlertButton productId={product.id} token={token} />}
          <View style={styles.actions}>
            <Button label={t("shop.addToCart")} kind="glass" disabled={!canBuy} onPress={onAddToCart} style={styles.action} />
            <Button label={t("shop.buyNow")} disabled={!canBuy} onPress={onBuyNow} style={styles.action} />
          </View>
        </View>
      </View>
    </Modal>
  );
}

const styles = StyleSheet.create({
  scrim: { flex: 1, backgroundColor: "rgba(0,0,0,0.4)" },
  sheet: { backgroundColor: color.light.bg, borderTopStartRadius: 22, borderTopEndRadius: 22, paddingBottom: space.xl },
  handle: { alignSelf: "center", width: 40, height: 4, borderRadius: 2, backgroundColor: color.glassBorder, marginTop: space.sm },
  body: { gap: space.md, padding: space.xl },
  pick: { flexDirection: "row", justifyContent: "space-between", alignItems: "center" },
  actions: { flexDirection: "row", gap: space.sm },
  action: { flex: 1 },
});
