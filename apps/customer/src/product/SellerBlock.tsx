import { color, Txt, space } from "@kovil/ui";
import { View } from "react-native";
import type { SellerIdentity } from "../api/types";
import { useT } from "../i18n";
import { FollowStoreButton } from "./FollowStoreButton";

/** Seller identity block required before checkout (E-Commerce Act art. 20, ADR-033). Follow pill when the store id is known. */
export function SellerBlock({ seller: s, storeId, token }: { seller: SellerIdentity; storeId?: string | undefined; token: string | null }) {
  const { t } = useT();
  return (
    <View style={{ gap: space.xs }} accessibilityLabel={t("shop.sellerIdentity")}>
      <Txt variant="caption" tone={color.trust.text}>{t("shop.soldBy", { name: s.name })}</Txt>
      {storeId ? <FollowStoreButton storeId={storeId} token={token} /> : null}
      <Txt variant="caption" faint>{t("shop.representative")}: {s.representative} · {t("shop.businessNo")}: {s.businessNo}</Txt>
      <Txt variant="caption" faint>{t("shop.mailOrderNo")}: {s.mailOrderNo} · {s.contact}</Txt>
    </View>
  );
}
