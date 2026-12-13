import { useT } from "../i18n";
import { Tabs } from "../ui/Tabs";

/** Shared underline tabs for 스토어 설정 (기본 정보 / 직원·권한 / 탈점). */
export function StoreTabs({ active }: { readonly active: "store" | "staff" | "withdraw" }) {
  const { t } = useT();
  return (
    <Tabs
      active={active}
      items={[
        { key: "store", label: t("store.tabStore"), to: "/store" },
        { key: "staff", label: t("store.tabStaff"), to: "/staff" },
        { key: "withdraw", label: t("store.tabWithdraw"), to: "/withdraw" },
      ]}
    />
  );
}
