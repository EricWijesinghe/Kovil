import { color, Txt, space } from "@kovil/ui";
import { View } from "react-native";
import type { SellerIdentity } from "../api/types";
import { useT } from "../i18n";
import { FollowStoreButton } from "./FollowStoreButton";

/** Sold-by line above the fold with Follow. The full identity block sits at the bottom of the page (SellerInfoRow). */
export function SellerBlock({ seller: s, storeId, token }: { seller: SellerIdentity; storeId?: string | undefined; token: string | null }) {
  const { t } = useT();
  return (
    <View style={{ gap: space.xs }}>
      <Txt variant="caption" tone={color.trust.text}>{t("shop.soldBy", { name: s.name })}</Txt>
      {storeId ? <FollowStoreButton storeId={storeId} token={token} /> : null}
    </View>
  );
}
