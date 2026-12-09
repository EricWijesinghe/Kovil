import { Button, Failed, GlassSheet, ListSkeleton, Txt, space } from "@kovil/ui";
import { useState } from "react";
import { View } from "react-native";
import { findVariant, firstInStock, sizesOf } from "../catalog/variants";
import { useLoadedProduct } from "../catalog/useLoadedProduct";
import { VariantPicker } from "../components/VariantPicker";
import { useT } from "../i18n";
import type { CartLine } from "./math";

export type OptionChoice = Omit<CartLine, "key" | "qty">;

/** Cart option change sheet (C-29): the same picker as the product page, so sold-out options cannot be chosen. Mount only while open. */
export function CartOptionSheet({ line, onClose, onChoose }: { line: CartLine; onClose: () => void; onChoose: (next: OptionChoice) => void }) {
  const { t, locale } = useT();
  const q = useLoadedProduct(line.productId, locale);
  const p = q.product;
  const current = p?.variants.find((v) => v.id === line.variantId);
  const [size, setSize] = useState(current?.size ?? "");
  const [color, setColor] = useState(current?.color ?? "");

  if (q.loading) return <GlassSheet visible onClose={onClose}><View style={{ padding: space.xl }}><ListSkeleton rows={2} /></View></GlassSheet>;
  if (q.error || !p) {
    return (
      <GlassSheet visible onClose={onClose}>
        <View style={{ padding: space.xl }}><Failed text={t("shop.loadError")} retryLabel={t("shop.retry")} onRetry={q.reload} /></View>
      </GlassSheet>
    );
  }
  const chosen = findVariant(p, size, color);
  const canSave = !!chosen && chosen.stock > 0 && chosen.id !== line.variantId;
  const pickSize = (s: string) => {
    setSize(s);
    setColor(firstInStock(p, s)?.color ?? color);
  };
  return (
    <GlassSheet visible onClose={onClose}>
      <View style={{ gap: space.md, padding: space.xl }}>
        <Txt variant="title">{t("shop.changeOptionTitle")}</Txt>
        <Txt variant="caption" faint>{p.title}</Txt>
        <VariantPicker product={p} size={size || sizesOf(p)[0] || ""} color={color} onSize={pickSize} onColor={setColor} />
        <Button
          label={t("shop.changeOptionSave")}
          disabled={!canSave}
          onPress={() => {
            if (!chosen) return;
            onChoose({ productId: line.productId, variantId: chosen.id, title: p.title, variantLabel: `${size} / ${color}`, unitKrw: p.priceKrw, stock: chosen.stock });
          }}
        />
      </View>
    </GlassSheet>
  );
}
