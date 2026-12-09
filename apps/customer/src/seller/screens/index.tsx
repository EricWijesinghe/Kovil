import { Button, GlassCard, Screen, Txt } from "@kovil/ui";
import { router } from "expo-router";
import { useT } from "../../i18n";

/** Seller dashboard: entry points; settlement and returns/reviews entry points (FR-SEL-008/009). */
export default function SellerDashboard() {
  const { t } = useT();
  return (
    <Screen>
      <Txt variant="title">{t("seller.dashboard")}</Txt>
      <GlassCard>
        <Button label={t("sellerDash.title")} onPress={() => router.push("/(seller)/dashboard")} />
        <Button label={t("seller.products")} onPress={() => router.push("/(seller)/products")} />
        <Button label={t("seller.newProduct")} kind="glass" onPress={() => router.push("/(seller)/products/new")} />
        <Button label={t("order.sellerOrders")} kind="glass" onPress={() => router.push("/(seller)/orders")} />
        <Button label={t("sellerCoupons.title")} kind="glass" onPress={() => router.push("/(seller)/coupons")} />
        <Button label={t("sellerMoney.title")} kind="glass" onPress={() => router.push("/(seller)/money")} />
        <Button label={t("sellerCoupons.title")} kind="glass" onPress={() => router.push("/(seller)/coupons")} />
        <Button label={t("sellerMoney.openStatus")} kind="glass" onPress={() => router.push("/(seller)/money/status")} />
        <Button label={t("sellerOps.returns.title")} kind="glass" onPress={() => router.push("/(seller)/returns")} />
        <Button label={t("sellerOps.reviews.title")} kind="glass" onPress={() => router.push("/(seller)/reviews")} />
        <Button label={t("qna.title")} kind="glass" onPress={() => router.push("/(seller)/qna")} />
        <Button label={t("sellerStaff.title")} kind="glass" onPress={() => router.push("/(seller)/staff")} />
        <Button label={t("sellerIntegration.title")} kind="glass" onPress={() => router.push("/(seller)/integration")} />
      </GlassCard>
    </Screen>
  );
}
