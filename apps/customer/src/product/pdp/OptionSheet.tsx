import { Ionicons } from "@expo/vector-icons";
import { Button, Chip, GlassSheet, Press, Txt, color, formatKrw, space } from "@kovil/ui";
import { useEffect, useState } from "react";
import { StyleSheet, View } from "react-native";
import { previewCheckout } from "../../api/coupons";
import type { Product } from "../../api/types";
import { colorDotOf, colorLabelOf } from "../../catalog/colorName";
import { preferredSizeSystem, sizeLabel } from "../../catalog/sizeConversion";
import { findVariant, firstInStock, optionChip, sizesOf } from "../../catalog/variants";
import { useT } from "../../i18n";
import { stockState } from "../stock";
import { clampQty, optionTotal } from "./pdpModel";

export interface OptionPick { variantId: string; size: string; color: string; qty: number; stock: number }

const uniqueColors = (p: Product) => [...new Set(p.variants.map((v) => v.color))];

/**
 * Option sheet (c-option, DF P1-2): colour dots with the buyer's-language name, sizes in the buyer's system with KR,
 * sold-out options struck through, quantity stepper, "Total (coupon applied)" and Add to cart + Buy now.
 */
export function OptionSheet({ product: p, visible, token, onClose, onSizeGuide, onAddToCart, onBuyNow }: {
  product: Product; visible: boolean; token: string | undefined; onClose: () => void; onSizeGuide: () => void;
  onAddToCart: (pick: OptionPick) => void; onBuyNow: (pick: OptionPick) => void;
}) {
  const { t } = useT();
  const system = preferredSizeSystem();
  const sizes = sizesOf(p);
  const [size, setSize] = useState(() => sizes.find((s) => firstInStock(p, s)) ?? sizes[0] ?? "");
  const [colorName, setColorName] = useState(() => firstInStock(p, size)?.color ?? p.variants[0]?.color ?? "");
  const [qty, setQty] = useState(1);
  const [discount, setDiscount] = useState(0);
  const variant = findVariant(p, size, colorName);
  const stock = variant?.stock ?? 0;
  const canBuy = !!variant && stock > 0;

  // Signed-in buyers see the best coupon applied; guests see the plain total. A failed quote shows no discount.
  useEffect(() => {
    if (!visible || !token || !variant || !canBuy) { setDiscount(0); return; }
    let live = true;
    previewCheckout(token, null, 0, [{ skuId: variant.id, qty }])
      .then((q) => { if (live) setDiscount(q.discountKrw); })
      .catch(() => { if (live) setDiscount(0); });
    return () => { live = false; };
  }, [visible, token, variant, qty, canBuy]);

  const totals = optionTotal(p.priceKrw, qty, discount);
  const pick = (): OptionPick | null => (variant && canBuy ? { variantId: variant.id, size, color: colorName, qty, stock } : null);
  const soldOut = t("shop.soldOut");
  const sizeText = sizeLabel(p.sizeReference, size, system);
  const colorText = variant ? colorLabelOf(variant, t) : colorName;

  return (
    <GlassSheet visible={visible} onClose={onClose}>
      <View style={styles.wrap}>
        <View style={styles.labelRow}>
          <Txt variant="caption" tone={color.text} style={styles.label}>{t("pdpx.option.color")}</Txt>
          <Txt variant="caption" dim>{colorText}</Txt>
        </View>
        <View style={styles.row}>
          {uniqueColors(p).map((c) => {
            const v = findVariant(p, size, c) ?? p.variants.find((x) => x.color === c);
            const out = !findVariant(p, size, c) || stockState(findVariant(p, size, c)?.stock ?? 0) === "out";
            const chip = optionChip(v ? colorLabelOf(v, t) : c, out, soldOut);
            return <Chip key={c} label={chip.label} dot={colorDotOf(v?.colorCode)} strike={chip.strike} selected={c === colorName}
              onPress={chip.selectable ? () => { setColorName(c); setQty(1); } : undefined} />;
          })}
        </View>
        <View style={styles.labelRow}>
          <Txt variant="caption" tone={color.text} style={styles.label}>{system ? t("pdpx.option.size", { system }) : t("pdpx.option.sizePlain")}</Txt>
          <Press onPress={onSizeGuide} accessibilityRole="link"><Txt variant="caption" style={styles.link}>{t("pdpx.info.sizeGuide")}</Txt></Press>
        </View>
        <View style={styles.row}>
          {sizes.map((s) => {
            const out = stockState(findVariant(p, s, colorName)?.stock ?? 0) === "out";
            const chip = optionChip(sizeLabel(p.sizeReference, s, system), out, soldOut);
            return <Chip key={s} label={chip.label} strike={chip.strike} selected={s === size}
              onPress={chip.selectable ? () => { setSize(s); setQty(1); } : undefined} />;
          })}
        </View>
        <Txt variant="caption" dim>{t("pdpx.option.note")}</Txt>
        <View style={styles.pick}>
          <Txt variant="body" style={styles.label}>{`${colorText} / ${sizeText}`}</Txt>
          <View style={styles.pickRow}>
            <View style={styles.qty}>
              <Press onPress={() => setQty((q) => clampQty(q - 1, stock))} disabled={qty <= 1} accessibilityRole="button" accessibilityLabel={t("pdpx.option.qtyDec")} style={styles.step}>
                <Ionicons name="remove" size={18} color={qty <= 1 ? color.textFaint : color.text} />
              </Press>
              <Txt variant="body" accessibilityLabel={t("shop.qty", { count: qty })}>{String(qty)}</Txt>
              <Press onPress={() => setQty((q) => clampQty(q + 1, stock))} disabled={qty >= stock} accessibilityRole="button" accessibilityLabel={t("pdpx.option.qtyInc")} style={styles.step}>
                <Ionicons name="add" size={18} color={qty >= stock ? color.textFaint : color.text} />
              </Press>
            </View>
            <Txt variant="bodyLg">{formatKrw(totals.subtotal)}</Txt>
          </View>
        </View>
        <View style={styles.total}>
          <Txt variant="body">{totals.discount > 0 ? t("pdpx.option.total") : t("pdpx.option.totalPlain")}</Txt>
          <View style={styles.totalAmt}>
            {totals.discount > 0 ? <Txt variant="body" tone={color.savings.text}>{`−${formatKrw(totals.discount)}`}</Txt> : null}
            <Txt variant="title">{formatKrw(totals.total)}</Txt>
          </View>
        </View>
        <View style={styles.two}>
          <View style={styles.half}><Button kind="glass" label={t("pdpx.option.addToCart")} disabled={!canBuy} onPress={() => { const x = pick(); if (x) onAddToCart(x); }} /></View>
          <View style={styles.half}><Button label={t("c.buyNow")} disabled={!canBuy} onPress={() => { const x = pick(); if (x) onBuyNow(x); }} /></View>
        </View>
      </View>
    </GlassSheet>
  );
}

const styles = StyleSheet.create({
  wrap: { gap: space.md },
  labelRow: { flexDirection: "row", alignItems: "center", justifyContent: "space-between" },
  label: { fontWeight: "700" },
  link: { textDecorationLine: "underline" },
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm },
  pick: { gap: space.sm, padding: space.md, borderRadius: 12, backgroundColor: color.light.paper },
  pickRow: { flexDirection: "row", alignItems: "center", justifyContent: "space-between" },
  qty: { flexDirection: "row", alignItems: "center", gap: space.md, borderWidth: 1, borderColor: color.line, borderRadius: 8 },
  step: { width: 36, height: 36, alignItems: "center", justifyContent: "center" },
  total: { flexDirection: "row", alignItems: "center", justifyContent: "space-between" },
  totalAmt: { alignItems: "flex-end" },
  two: { flexDirection: "row", gap: space.sm },
  half: { flex: 1 },
});
