import { color, Icon, Press, space, Txt } from "@kovil/ui";
import { useState } from "react";
import { StyleSheet, View } from "react-native";
import type { SellerIdentity } from "../api/types";
import { useT } from "../i18n";

/**
 * Collapsed seller identity at the bottom of the product page (E-Commerce Act art. 20, 관-08).
 * Every field is the seller's own; an empty field shows a dash rather than being dropped.
 */
export function SellerInfoRow({ seller: s }: { seller: SellerIdentity }) {
  const { t } = useT();
  const [open, setOpen] = useState(false);
  const fields: [string, string | undefined][] = [
    [t("shop.businessName"), s.name],
    [t("shop.representative"), s.representative],
    [t("shop.address"), s.address],
    [t("shop.phone"), s.phone],
    [t("shop.email"), s.contact],
    [t("shop.mailOrderNo"), s.mailOrderNo],
    [t("shop.businessNo"), s.businessNo],
  ];
  return (
    <View style={styles.wrap}>
      <Press
        onPress={() => setOpen((v) => !v)}
        accessibilityRole="button"
        accessibilityState={{ expanded: open }}
        accessibilityLabel={t("shop.sellerIdentity")}
        style={styles.head}
      >
        <Txt variant="body">{t("shop.sellerIdentity")}</Txt>
        <View style={{ transform: [{ rotate: open ? "90deg" : "0deg" }] }}>
          <Icon name="chevron" size={16} color={color.textDim} />
        </View>
      </Press>
      {open ? fields.map(([label, value]) => (
        <View key={label} style={styles.line}>
          <Txt variant="caption" faint>{label}</Txt>
          <Txt variant="body">{value || "–"}</Txt>
        </View>
      )) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  wrap: { gap: space.sm, paddingHorizontal: space.xl },
  head: { flexDirection: "row", justifyContent: "space-between", alignItems: "center", paddingVertical: space.sm },
  line: { gap: space.xs / 2 },
});
