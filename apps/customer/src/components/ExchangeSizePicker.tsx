import { Txt } from "@kovil/ui";
import { useState } from "react";
import { findVariant } from "../catalog/variants";
import type { Product } from "../api/types";
import { useT } from "../i18n";
import { VariantPicker } from "./VariantPicker";

/** Exchange size picker: reuses the product VariantPicker and reports the in-stock variant's public id. */
export function ExchangeSizePicker({ product, onPick }: {
  product: Product | undefined; onPick: (skuId: string | undefined) => void;
}) {
  const { t } = useT();
  if (!product) return <Txt variant="caption" dim>{t("returns.exchangeUnavailable")}</Txt>;
  return <ExchangeVariants product={product} onPick={onPick} />;
}

function ExchangeVariants({ product, onPick }: { product: Product; onPick: (skuId: string | undefined) => void }) {
  const [size, setSize] = useState("");
  const [color, setColor] = useState("");
  const pick = (s: string, c: string) => {
    const variant = findVariant(product, s, c);
    onPick(variant && variant.stock > 0 ? variant.id : undefined);
  };
  return (
    <VariantPicker
      product={product}
      size={size}
      color={color}
      onSize={(s) => { setSize(s); setColor(""); onPick(undefined); }}
      onColor={(c) => { setColor(c); pick(size, c); }}
    />
  );
}
