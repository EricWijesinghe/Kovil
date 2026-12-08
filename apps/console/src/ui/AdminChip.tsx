import { t } from "../i18n/useT";

/** Red ADMIN chip: marks the admin console and separates it from the seller center. */
export function AdminChip() {
  return (
    <span className="inline-flex rounded bg-admin-chip px-1.5 py-px text-[11px] font-extrabold tracking-wide text-white">
      {t("cn.adminChip")}
    </span>
  );
}
