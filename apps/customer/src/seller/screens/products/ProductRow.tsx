import { Button, color, Press, Price, space, Txt } from "@kovil/ui";
import { Image } from "expo-image";
import { router } from "expo-router";
import { StyleSheet, View } from "react-native";
import type { SellerProductListItem } from "../../../api/catalog";
import { useT } from "../../../i18n";
import { InlineEditCell } from "./InlineEditCell";
import { isSoldOutProduct, pNumber, productStatusView, totalStock } from "./listView";
import { discountCellLabel, formatListDate } from "./productRowView";
import { parseKrwInput, parseStockInput, saleToggle } from "./quickEdit";

interface Props {
  p: SellerProductListItem;
  describeError: (e: unknown) => string;
  onSavePrice: (price: number) => Promise<void>;
  onSaveStock: (variantId: string, stock: number) => Promise<void>;
  onToggleSale: () => void;
  onOpenDiscount: () => void;
  onOpenOptions: () => void;
}

/** One dense list row (s-products): thumbnail and name, inline price and stock, discount, status and actions. */
export function ProductRow({ p, describeError, onSavePrice, onSaveStock, onToggleSale, onOpenDiscount, onOpenOptions }: Props) {
  const { t } = useT();
  const status = productStatusView(p);
  const toggle = saleToggle(p.status);
  const photo = p.images[0];
  const onlyVariant = p.variants.length === 1 ? p.variants[0] : undefined;
  return (
    <View style={styles.row}>
      <View style={[styles.cell, styles.product]}>
        {photo ? (
          <Image source={{ uri: photo }} style={styles.thumb} contentFit="cover" accessibilityLabel={t("seller.productList.thumbAlt")} />
        ) : (
          <View style={styles.thumb} />
        )}
        <View style={styles.grow}>
          <Txt variant="bodyLg">{p.title}</Txt>
          <Txt variant="caption" dim>{t("seller.productList.pNumber", { number: pNumber(p.id).slice(2) })} · {p.category}</Txt>
        </View>
      </View>
      <View style={styles.cell}>
        <InlineEditCell
          accessibilityLabel={t("seller.price")}
          display={<Price krw={p.priceKrw} />}
          initial={String(p.priceKrw)}
          parse={parseKrwInput}
          describeError={describeError}
          onSave={onSavePrice}
        />
      </View>
      <View style={styles.cell}>
        <Press onPress={onOpenDiscount} accessibilityRole="button">
          <Txt variant="caption" tone={p.activeDiscount ? color.brand.onBg : undefined}>{discountCellLabel(p, t)}</Txt>
        </Press>
      </View>
      <View style={styles.cell}>
        {onlyVariant ? (
          <InlineEditCell
            accessibilityLabel={t("seller.stock")}
            display={<Txt variant="caption">{String(onlyVariant.stock)}</Txt>}
            initial={String(onlyVariant.stock)}
            parse={parseStockInput}
            describeError={describeError}
            onSave={(stock) => onSaveStock(onlyVariant.id, stock)}
          />
        ) : (
          <View style={styles.grow}>
            {p.variants.map((v) => (
              <InlineEditCell
                key={v.id}
                accessibilityLabel={`${v.size} ${v.color} ${t("seller.stock")}`}
                display={<Txt variant="caption">{`${v.size} / ${v.color}: ${v.stock}`}</Txt>}
                initial={String(v.stock)}
                parse={parseStockInput}
                describeError={describeError}
                onSave={(stock) => onSaveStock(v.id, stock)}
              />
            ))}
            {p.variants.length === 0 ? <Txt variant="caption">{String(totalStock(p))}</Txt> : null}
          </View>
        )}
      </View>
      <View style={styles.cell}>
        <Txt variant="caption" tone={status.danger ? color.danger : undefined}>
          {t(isSoldOutProduct(p) ? "seller.productList.tabSoldOut" : status.labelKey)}
        </Txt>
        {status.note !== null ? <Txt variant="caption" dim>{status.note || t("seller.product.noReason")}</Txt> : null}
      </View>
      <View style={styles.cell}>
        <Txt variant="caption" dim>{formatListDate(p.createdAt, t("seller.productList.noDate"))}</Txt>
      </View>
      <View style={[styles.cell, styles.actions]}>
        <Button label={t("sellerDiscount.open")} kind="glass" onPress={onOpenDiscount} />
        {toggle ? (
          <Button label={toggle === "stop" ? t("seller.product.quickEdit.stopSale") : t("seller.product.quickEdit.resumeSale")} kind="glass" onPress={onToggleSale} />
        ) : null}
        <Button label={t("soldOut.title")} kind="glass" onPress={onOpenOptions} />
        {p.status === "TAKEN_DOWN" ? (
          <Button label={t("sellerDeleted.viewReason")} kind="glass" onPress={() => router.push(`/(seller)/products/deleted/${encodeURIComponent(p.id)}`)} />
        ) : null}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: "row", flexWrap: "wrap", gap: space.sm, paddingVertical: space.sm, borderBottomWidth: 1, borderBottomColor: color.solidGlassBorder },
  cell: { minWidth: 120, flexGrow: 1, gap: space.xs },
  product: { flexDirection: "row", alignItems: "center", minWidth: 220, gap: space.sm },
  actions: { flexDirection: "row", flexWrap: "wrap", gap: space.xs, minWidth: 260 },
  thumb: { width: 44, height: 44, borderRadius: 4, backgroundColor: color.solidGlass },
  grow: { flex: 1, gap: space.xs },
});
