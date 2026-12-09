import { PageTitle, TabBar } from "../ui/primitives";
import { CouponAdminPanel } from "../promo/CouponAdminScreen";
import { PointsPanel } from "./Points";
import { t } from "../i18n/useT";

export type CouponsPointsTab = "coupons" | "points";
export const COUPONS_POINTS_TABS: CouponsPointsTab[] = ["coupons", "points"];

/** Prototype a-coupons: one 쿠폰·포인트 screen. Tabs pick the panel; the old /promo/coupons and /points routes redirect here. */
export function CouponsPointsScreen({ tab, onTab }: { tab: CouponsPointsTab; onTab: (tab: CouponsPointsTab) => void }) {
  return (
    <>
      <PageTitle>{t("couponsPoints.title")}</PageTitle>
      <TabBar
        label={t("couponsPoints.title")}
        value={tab}
        onChange={onTab}
        items={COUPONS_POINTS_TABS.map((k) => ({ key: k, text: t(k === "coupons" ? "promo.admin.title" : "pts.title") }))}
      />
      {tab === "coupons" ? <CouponAdminPanel /> : <PointsPanel />}
    </>
  );
}
