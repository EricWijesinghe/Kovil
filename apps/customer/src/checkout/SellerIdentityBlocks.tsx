import { Txt, space } from "@kovil/ui";
import { View } from "react-native";
import type { CartSeller } from "../api/commerceTypes";
import { useT } from "../i18n";

/** One identity block per seller group on checkout (E-Commerce Act art. 13/20, ADR-033). */
export function SellerIdentityBlocks({ sellers }: { sellers: readonly CartSeller[] }) {
  const { t } = useT();
  return (
    <View style={{ gap: space.sm }}>
      {sellers.map((g) => {
        const s = g.identity;
        return (
          <View key={g.sellerId} style={{ gap: space.xs }} accessibilityLabel={t("shop.sellerIdentity")}>
            <Txt variant="caption" dim>{t("shop.soldBy", { name: s.name })}</Txt>
            <Txt variant="caption" faint>{t("shop.representative")}: {s.representative} · {t("shop.businessNo")}: {s.businessNo}</Txt>
            <Txt variant="caption" faint>{t("shop.mailOrderNo")}: {s.mailOrderNo}</Txt>
            <Txt variant="caption" faint>{t("shop.address")}: {s.address || "-"} · {t("shop.contact")}: {s.contact}</Txt>
          </View>
        );
      })}
    </View>
  );
}
