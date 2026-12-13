import { useT } from "../i18n";
import { Tabs } from "../ui/Tabs";

/** Shared underline tabs for 스토어 설정 (기본 정보 / 직원·권한 / 정산 계좌 / 탈점), prototype s-store order. */
export function StoreTabs({ active }: { readonly active: "store" | "staff" | "payout" | "withdraw" }) {
  const { t } = useT();
  return (
    <Tabs
      active={active}
      items={[
        { key: "store", label: t("store.tabStore"), to: "/store" },
        { key: "staff", label: t("store.tabStaff"), to: "/staff" },
        { key: "payout", label: t("store.tabPayout"), to: "/payout-account" },
        { key: "withdraw", label: t("store.tabWithdraw"), to: "/withdraw" },
      ]}
    />
  );
}
