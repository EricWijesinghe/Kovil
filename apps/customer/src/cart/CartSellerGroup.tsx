import { Glass, Press, Price, Txt, color, formatKrw, radius, space } from "@kovil/ui";
import { Ionicons } from "@expo/vector-icons";
import { View } from "react-native";
import { useT } from "../i18n";
import { type CartLine } from "./math";
import { shippingDisplay } from "./selection";

/** One seller's lines with the server's shipping fee and free-shipping progress (each seller ships separately). */
export function CartSellerGroup({ name, subtotalKrw, shippingKrw, freeShippingMinKrw, lines, selected, onToggle, onQty, onRemove, onOption }: {
  name?: string | undefined;
  subtotalKrw: number;
  shippingKrw?: number | undefined;
  freeShippingMinKrw?: number | null | undefined;
  lines: readonly CartLine[];
  selected: readonly string[];
  onToggle: (key: string) => void;
  onQty: (key: string, qty: number) => void;
  onRemove: (key: string) => void;
  onOption: (line: CartLine) => void;
}) {
  const { t } = useT();
  const shipping = shippingKrw === undefined ? null : shippingDisplay(subtotalKrw, shippingKrw, freeShippingMinKrw);
  return (
    <Glass radius={radius.lg} style={{ padding: space.md, gap: space.sm }}>
      {name ? <Txt variant="bodyLg">{name}</Txt> : null}
      {lines.map((l) => (
        <LineRow key={l.key} line={l} on={selected.includes(l.key)} onToggle={() => onToggle(l.key)} onQty={(q) => onQty(l.key, q)} onRemove={() => onRemove(l.key)} onOption={() => onOption(l)} />
      ))}
      {shipping === null ? null : (
        <View style={{ gap: space.xs }}>
          {shipping.kind === "free" ? (
            <Txt variant="caption" tone={color.savings.text}>{t("shop.freeShipping")}</Txt>
          ) : (
            <Txt variant="caption" dim>{t("cart.shippingFee", { amount: formatKrw(shipping.feeKrw) })}</Txt>
          )}
          {shipping.kind === "fee" && shipping.moreForFreeKrw !== undefined ? (
            <>
              <Txt variant="caption" dim>{t("cart.moreForFree", { amount: formatKrw(shipping.moreForFreeKrw) })}</Txt>
              <View style={{ height: 4, borderRadius: 2, backgroundColor: color.glassBorder, overflow: "hidden" }}>
                <View style={{ width: `${shipping.progress ?? 0}%`, height: 4, backgroundColor: color.savings.text }} />
              </View>
            </>
          ) : null}
        </View>
      )}
    </Glass>
  );
}

function LineRow({ line, on, onToggle, onQty, onRemove, onOption }: {
  line: CartLine;
  on: boolean;
  onToggle: () => void;
  onQty: (q: number) => void;
  onRemove: () => void;
  onOption: () => void;
}) {
  const { t } = useT();
  if (line.soldOut) {
    return (
      <View style={{ flexDirection: "row", alignItems: "center", gap: space.sm, opacity: 0.5 }}>
        <View style={{ flex: 1, gap: 2 }}>
          <Txt numberOfLines={2}>{line.title}</Txt>
          <Txt variant="caption" dim>{line.variantLabel}</Txt>
          <Txt variant="caption" tone={color.danger}>{t("cart.soldOutRemove")}</Txt>
        </View>
        <Press onPress={onRemove} accessibilityLabel={t("cart.remove")} accessibilityRole="button" haptic={false}>
          <Txt variant="caption">{t("cart.remove")}</Txt>
        </Press>
      </View>
    );
  }
  return (
    <View style={{ flexDirection: "row", alignItems: "flex-start", gap: space.sm }}>
      <Press onPress={onToggle} accessibilityRole="checkbox" accessibilityState={{ checked: on }} accessibilityLabel={t("cart.select", { name: line.title })} haptic={false}>
        <Ionicons name={on ? "checkbox" : "square-outline"} size={22} color={on ? color.savings.text : color.textFaint} />
      </Press>
      <View style={{ flex: 1, gap: space.xs }}>
        <Txt numberOfLines={2}>{line.title}</Txt>
        <Txt variant="caption" dim>{line.variantLabel}</Txt>
        <Press onPress={onOption} accessibilityRole="button" accessibilityLabel={t("shop.changeOption")} haptic={false}>
          <Txt variant="caption" tone={color.trust.text}>{t("shop.changeOption")}</Txt>
        </Press>
        <View style={{ flexDirection: "row", alignItems: "center", justifyContent: "space-between" }}>
          <View style={{ flexDirection: "row", alignItems: "center", gap: space.md }}>
            <Press onPress={() => onQty(line.qty - 1)} accessibilityLabel={t("shop.decrease")} accessibilityRole="button" haptic={false}>
              <Txt variant="bodyLg" style={{ minWidth: 36, textAlign: "center" }}>−</Txt>
            </Press>
            <Txt variant="bodyLg" accessibilityLabel={t("shop.qty", { count: line.qty })}>{line.qty}</Txt>
            <Press onPress={() => onQty(line.qty + 1)} accessibilityLabel={t("shop.increase")} accessibilityRole="button" haptic={false} disabled={line.qty >= line.stock}>
              <Txt variant="bodyLg" tone={line.qty >= line.stock ? color.textFaint : color.text} style={{ minWidth: 36, textAlign: "center" }}>+</Txt>
            </Press>
          </View>
          <Price krw={line.unitKrw * line.qty} />
        </View>
      </View>
    </View>
  );
}
